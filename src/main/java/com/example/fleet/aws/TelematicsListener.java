package com.example.fleet.aws;

import com.example.fleet.domain.TelematicsEvent;
import com.example.fleet.service.TelematicsIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageBatchRequestEntry;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Consumes telematics sessions from SQS. Messages are processed in parallel and the gateway may
 * deliver the same event more than once, so already processed event ids are skipped.
 */
@Component
@ConditionalOnProperty(name = "fleet.telematics.enabled", havingValue = "true", matchIfMissing = true)
public class TelematicsListener {

    private static final Logger log = LoggerFactory.getLogger(TelematicsListener.class);

    private final Map<String, Boolean> processedEventIds = new ConcurrentHashMap<>();

    @Autowired
    private SqsClient sqsClient;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private TelematicsIngestionService ingestionService;

    @Value("${aws.sqs.utilization-queue}")
    private String telematicsQueue;

    @Scheduled(fixedDelayString = "${fleet.telematics.poll-ms}")
    public void poll() {
        String queueUrl = sqsClient.getQueueUrl(r -> r.queueName(telematicsQueue)).queueUrl();
        List<Message> messages = sqsClient.receiveMessage(r -> r.queueUrl(queueUrl).maxNumberOfMessages(10)).messages();
        if (messages.isEmpty()) {
            return;
        }
        log.info("Received {} telematics messages", messages.size());

        ExecutorService executor = Executors.newFixedThreadPool(4);
        for (Message message : messages) {
            executor.submit(() -> handle(message));
        }

        // acknowledge the batch so SQS does not redeliver it
        sqsClient.deleteMessageBatch(r -> r.queueUrl(queueUrl).entries(messages.stream()
                .map(m -> DeleteMessageBatchRequestEntry.builder()
                        .id(m.messageId())
                        .receiptHandle(m.receiptHandle())
                        .build())
                .toList()));
    }

    private void handle(Message message) {
        try {
            log.info("Processing telematics message {}", message.body());
            TelematicsEvent event = jsonMapper.readValue(message.body(), TelematicsEvent.class);

            if (processedEventIds.containsKey(event.eventId())) {
                log.debug("Skipping duplicate telematics event {}", event.eventId());
                return;
            }
            ingestionService.ingest(event);
            processedEventIds.put(event.eventId(), Boolean.TRUE);
        } catch (Exception e) {
            log.warn("Skipping invalid telematics message {}", message.messageId(), e);
        }
    }
}
