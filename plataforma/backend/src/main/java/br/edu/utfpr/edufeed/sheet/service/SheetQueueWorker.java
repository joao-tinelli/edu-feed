package br.edu.utfpr.edufeed.sheet.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import br.edu.utfpr.edufeed.feedback.service.SheetFeedbackService;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordenador da fila de processamento de folhas: reclama lotes com {@code SKIP LOCKED},
 * despacha ao pool limitado de threads (padrão 2 trabalhadores) e recupera folhas presas em {@code PROCESSING}.
 */
@Service
public class SheetQueueWorker {

    private static final Logger log = LoggerFactory.getLogger(SheetQueueWorker.class);
    public static final Duration STUCK_PROCESSING_TIMEOUT = Duration.ofMinutes(10);

    private final SheetClaimService claimService;
    private final SheetProcessingService processingService;
    private final SheetFeedbackService feedbackService;
    private final AnswerSheetRepository sheetRepository;
    private final Clock clock;
    private final int batchSize;
    private final ExecutorService workerPool;

    public SheetQueueWorker(
            SheetClaimService claimService,
            SheetProcessingService processingService,
            SheetFeedbackService feedbackService,
            AnswerSheetRepository sheetRepository,
            Clock clock,
            @Value("${edufeed.queue.worker-threads:2}") int workerThreads,
            @Value("${edufeed.queue.batch-size:4}") int batchSize) {
        this.claimService = claimService;
        this.processingService = processingService;
        this.feedbackService = feedbackService;
        this.sheetRepository = sheetRepository;
        this.clock = clock;
        this.batchSize = Math.max(1, batchSize);
        int safeThreads = Math.max(1, workerThreads);
        this.workerPool = Executors.newFixedThreadPool(safeThreads, r -> {
            Thread t = new Thread(r, "edufeed-sheet-worker");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Executa uma passada do agendador: reserva até {@code batchSize} folhas prontas na fila (e retentativas de feedback em segundo plano)
     * e processa-as no pool limitado de trabalhadores, aguardando a conclusão do lote antes da próxima passada.
     */
    public int pollAndProcessBatch() {
        List<Long> claimedIds = claimService.claimNextBatch(batchSize);
        List<Long> feedbackRetryIds = claimService.claimNextFeedbackRetryBatch(batchSize);
        if (claimedIds.isEmpty() && feedbackRetryIds.isEmpty()) {
            return 0;
        }
        List<CompletableFuture<Void>> futures = new ArrayList<>(claimedIds.size() + feedbackRetryIds.size());
        for (Long sheetId : claimedIds) {
            futures.add(CompletableFuture.runAsync(
                    () -> processingService.processClaimedSheet(sheetId),
                    workerPool));
        }
        for (Long sheetId : feedbackRetryIds) {
            futures.add(CompletableFuture.runAsync(
                    () -> feedbackService.generateInitialOrBackgroundFeedback(sheetId),
                    workerPool));
        }
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        return claimedIds.size() + feedbackRetryIds.size();
    }

    /**
     * Drena todas as folhas atualmente elegíveis na fila (útil para testes determinísticos).
     */
    public int drainAvailableQueue() {
        int total = 0;
        while (true) {
            int processed = pollAndProcessBatch();
            if (processed == 0) {
                break;
            }
            total += processed;
        }
        return total;
    }

    /**
     * Recupera folhas presas em {@code PROCESSING} há mais de 10 minutos, recolocando-as em {@code QUEUED} (CA-13.7).
     */
    @Transactional
    public int recoverStuckProcessingSheets() {
        Instant now = clock.instant();
        Instant threshold = now.minus(STUCK_PROCESSING_TIMEOUT);
        List<AnswerSheet> stuck = sheetRepository.findStuckProcessingSheets(threshold);
        for (AnswerSheet sheet : stuck) {
            sheet.recoverFromStuckProcessing(now);
        }
        if (!stuck.isEmpty()) {
            sheetRepository.flush();
            log.warn("Recuperadas {} folha(s) presas em PROCESSING há mais de 10 minutos.", stuck.size());
        }
        return stuck.size();
    }

    @PreDestroy
    void shutdown() {
        workerPool.shutdown();
        try {
            workerPool.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
