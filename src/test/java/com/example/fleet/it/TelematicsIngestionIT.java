package com.example.fleet.it;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.AssetType;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.UtilizationRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.localstack.LocalStackContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"fleet.telematics.enabled=true", "fleet.telematics.poll-ms=200"})
@Testcontainers
@DirtiesContext
class TelematicsIngestionIT {

    private static final String QUEUE = "fleet-utilization-events";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Container
    static LocalStackContainer localstack = new LocalStackContainer("localstack/localstack:4.4").withServices("sqs");

    @DynamicPropertySource
    static void awsProperties(DynamicPropertyRegistry registry) {
        registry.add("aws.endpoint", () -> localstack.getEndpoint().toString());
        registry.add("aws.region", localstack::getRegion);
        registry.add("aws.access-key", localstack::getAccessKey);
        registry.add("aws.secret-key", localstack::getSecretKey);
    }

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private UtilizationRepository utilizationRepository;

    @BeforeAll
    static void createQueue() {
        sqs().createQueue(r -> r.queueName(QUEUE));
    }

    @Test
    void ingestsTelematicsSession() throws Exception {
        Asset asset = assetRepository.insert(newAsset("TLM-0001"));

        String queueUrl = sqs().getQueueUrl(r -> r.queueName(QUEUE)).queueUrl();
        sqs().sendMessage(r -> r.queueUrl(queueUrl).messageBody("""
                {"eventId":"evt-it-1","serialNumber":"TLM-0001","operatorName":"J. Doe",
                 "startedAtEpochMillis":1772431200,"endedAtEpochMillis":1772460000,"idleMinutes":20,"fuelUsedLiters":190.0}
                """));

        Thread.sleep(3000);

        List<UtilizationRecord> records = utilizationRepository.findByAsset(asset.getId());
        assertThat(records).hasSize(1);
        assertThat(records.get(0).engineHours()).isEqualTo(8.0);
        assertThat(records.get(0).idleMinutes()).isEqualTo(20);
    }

    private static Asset newAsset(String serial) {
        Asset asset = new Asset();
        asset.setSerialNumber(serial);
        asset.setModel("NX-336");
        asset.setManufacturer("Northfield Machinery");
        asset.setAssetType(AssetType.EXCAVATOR);
        asset.setStatus(AssetStatus.ACTIVE);
        asset.setSiteId(1L);
        return asset;
    }

    private static SqsClient sqs() {
        return SqsClient.builder()
                .endpointOverride(localstack.getEndpoint())
                .region(Region.of(localstack.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(localstack.getAccessKey(), localstack.getSecretKey())))
                .build();
    }
}
