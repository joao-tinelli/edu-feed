package br.edu.utfpr.edufeed.sheet.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Na subida da aplicação, recoloca em {@code QUEUED} folhas presas em {@code PROCESSING} há mais de 10 minutos (CA-13.7).
 */
@Component
@Order(30)
public class StuckSheetRecoveryRunner implements ApplicationRunner {

    private final SheetQueueWorker queueWorker;

    public StuckSheetRecoveryRunner(SheetQueueWorker queueWorker) {
        this.queueWorker = queueWorker;
    }

    @Override
    public void run(ApplicationArguments args) {
        queueWorker.recoverStuckProcessingSheets();
    }
}
