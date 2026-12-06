package com.fdb.frankfurt.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 10. Observability: central registry of custom business metrics.
 * <p>
 * All metrics are prefixed with {@code fdb.} so they stand apart from the
 * default JVM/Spring Boot metrics in Prometheus. Exposed through the
 * standard {@code /actuator/prometheus} endpoint (see application.yml).
 */
@Service
public class MetricsService {

    private final MeterRegistry registry;
    private final AtomicBoolean simulatorActive = new AtomicBoolean(false);
    private final AtomicLong dlqDepth = new AtomicLong(0);
    private final AtomicLong lastTransferAmount = new AtomicLong(0);

    private final Counter transfersReceivedCounter;
    private final Counter transfersProcessedCounter;
    private final Counter transfersFailedCounter;
    private final Counter outboxPublishedCounter;
    private final Counter anomalyAlertsCounter;
    private final Counter dlqMessagesCounter;
    private final Timer transferProcessingTimer;

    public MetricsService(MeterRegistry registry) {
        this.registry = registry;

        this.transfersReceivedCounter = Counter.builder("fdb.transfers.received")
                .description("Total transfer requests received by the API")
                .register(registry);
        this.transfersProcessedCounter = Counter.builder("fdb.transfers.processed")
                .description("Total transfers successfully processed by the consumer")
                .register(registry);
        this.transfersFailedCounter = Counter.builder("fdb.transfers.failed")
                .description("Total transfers failed during consumption")
                .register(registry);
        this.outboxPublishedCounter = Counter.builder("fdb.outbox.published")
                .description("Total outbox events published to Kafka")
                .register(registry);
        this.anomalyAlertsCounter = Counter.builder("fdb.anomaly.alerts")
                .description("Total anomaly alerts published to Redis")
                .register(registry);
        this.dlqMessagesCounter = Counter.builder("fdb.dlq.messages")
                .description("Total messages sent to DLQ (Dead Letter Queue)")
                .register(registry);
        this.transferProcessingTimer = Timer.builder("fdb.transfer.processing")
                .description("Latency of transfer processing inside the consumer")
                .register(registry);
    }

    public void setSimulatorActive(boolean active) {
        this.simulatorActive.set(active);
    }

    public void recordLastTransferAmount(long amount) {
        this.lastTransferAmount.set(amount);
    }

    public void recordTransferReceived() {
        if (transfersReceivedCounter != null) {
            transfersReceivedCounter.increment();
        }
    }

    public void recordOutboxPublished() {
        if (outboxPublishedCounter != null) {
            outboxPublishedCounter.increment();
        }
    }

    public void recordProcessing(long processingTimeMs, boolean success) {
        if (success) {
            if (transfersProcessedCounter != null) {
                transfersProcessedCounter.increment();
            }
        } else {
            if (transfersFailedCounter != null) {
                transfersFailedCounter.increment();
            }
        }
        if (transferProcessingTimer != null) {
            transferProcessingTimer.record(Duration.ofMillis(processingTimeMs));
        }
    }
}