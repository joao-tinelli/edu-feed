package br.edu.utfpr.edufeed.sheet.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "edufeed.queue.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class SheetQueueScheduler {

    private final SheetQueueWorker queueWorker;

    public SheetQueueScheduler(SheetQueueWorker queueWorker) {
        this.queueWorker = queueWorker;
    }

    @Scheduled(fixedDelayString = "${edufeed.queue.poll-interval-ms:5000}")
    public void pollQueue() {
        queueWorker.pollAndProcessBatch();
    }
}
