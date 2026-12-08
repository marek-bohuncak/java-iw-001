package com.example.fleet.aws;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.UtilizationRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Publishes utilization events to SQS so that billing and maintenance planning can react to them.
 */
@Component
public class UtilizationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(UtilizationEventPublisher.class);

    @Autowired
    private SqsClient sqsClient;

    @Autowired
    private JsonMapper jsonMapper;

    @Value("${aws.sqs.utilization-queue}")
    private String queueName;

    public void publishUtilizationRecorded(Asset asset, UtilizationRecord record) {
        try {
            String queueUrl = sqsClient.getQueueUrl(r -> r.queueName(queueName)).queueUrl();

            Map<String, Object> payload = new HashMap<>();
            payload.put("eventType", "UTILIZATION_RECORDED");
            payload.put("assetId", asset.getId());
            payload.put("serialNumber", asset.getSerialNumber());
            payload.put("operatorName", record.operatorName());
            payload.put("engineHours", record.engineHours());
            payload.put("totalEngineHours", asset.getTotalEngineHours());
            payload.put("recordedAt", LocalDateTime.now().toString());

            sqsClient.sendMessage(r -> r.queueUrl(queueUrl).messageBody(jsonMapper.writeValueAsString(payload)));
            log.info("Published utilization event for asset {}", asset.getSerialNumber());
        } catch (Exception e) {
            log.error("Failed to publish utilization event for asset " + asset.getId(), e);
        }
    }
}
