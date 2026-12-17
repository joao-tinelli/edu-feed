package br.edu.utfpr.edufeed.sheet.service;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reserva folhas da fila usando {@code SELECT ... FOR UPDATE SKIP LOCKED} em transação curta,
 * garantindo exclusão mútua entre trabalhadores concorrentes sem segurar lock durante a chamada ao VLM (CA-13.9).
 */
@Service
public class SheetClaimService {

    private final AnswerSheetRepository sheetRepository;
    private final Clock clock;

    public SheetClaimService(AnswerSheetRepository sheetRepository, Clock clock) {
        this.sheetRepository = sheetRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<Long> claimNextBatch(int batchSize) {
        Instant now = clock.instant();
        List<Long> ids = sheetRepository.lockClaimableSheetIds(
                OffsetDateTime.ofInstant(now, ZoneOffset.UTC),
                Math.max(1, batchSize));
        if (ids.isEmpty()) {
            return List.of();
        }
        List<AnswerSheet> claimed = sheetRepository.findAllById(ids);
        for (AnswerSheet sheet : claimed) {
            sheet.markProcessing(now);
        }
        sheetRepository.flush();
        return ids;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<Long> claimNextFeedbackRetryBatch(int batchSize) {
        Instant now = clock.instant();
        List<Long> ids = sheetRepository.lockClaimableFeedbackRetrySheetIds(
                OffsetDateTime.ofInstant(now, ZoneOffset.UTC),
                Math.max(1, batchSize));
        if (ids.isEmpty()) {
            return List.of();
        }
        Instant leaseUntil = now.plus(SheetQueueWorker.STUCK_PROCESSING_TIMEOUT);
        List<AnswerSheet> claimed = sheetRepository.findAllById(ids);
        for (AnswerSheet sheet : claimed) {
            sheet.scheduleFeedbackRetry(sheet.getFeedbackAttempts(), leaseUntil);
        }
        sheetRepository.flush();
        return ids;
    }
}
