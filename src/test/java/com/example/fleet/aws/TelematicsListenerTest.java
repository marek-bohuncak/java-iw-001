package com.example.fleet.aws;

import com.example.fleet.domain.TelematicsEvent;
import com.example.fleet.service.TelematicsIngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlResponse;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.util.Base64;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class TelematicsListenerTest {

    private static final String EVENT = """
            {"eventId":"evt-1","serialNumber":"SN-1","operatorName":"J. Doe","startedAtEpochMillis":1772431200,"endedAtEpochMillis":1772460000,"idleMinutes":20,"fuelUsedLiters":190.0}
            """;

    @Mock
    private SqsClient sqsClient;

    @Mock
    private TelematicsIngestionService ingestionService;

    @InjectMocks
    private TelematicsListener listener;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(listener, "jsonMapper", JsonMapper.builder().build());
        ReflectionTestUtils.setField(listener, "telematicsQueue", "test-queue");
        when(sqsClient.getQueueUrl(any(Consumer.class)))
                .thenReturn(GetQueueUrlResponse.builder().queueUrl("http://sqs/test-queue").build());
    }

    @Test
    void ingestsEventAndAcknowledgesBatch() {
        receive(message("m-1", EVENT));

        listener.poll();

        ArgumentCaptor<TelematicsEvent> event = ArgumentCaptor.forClass(TelematicsEvent.class);
        verify(ingestionService, timeout(1000)).ingest(event.capture());
        assertThat(event.getValue().serialNumber()).isEqualTo("SN-1");
        assertThat(event.getValue().idleMinutes()).isEqualTo(20);
        verify(sqsClient).deleteMessageBatch(any(Consumer.class));
    }

    @Test
    void skipsEventThatWasAlreadyProcessed() {
        receive(message("m-1", EVENT));
        listener.poll();
        verify(ingestionService, timeout(1000)).ingest(any());

        receive(message("m-2", EVENT));
        listener.poll();

        verify(ingestionService, timeout(1000).times(1)).ingest(any());
    }

    @Test
    void doesNothingWhenQueueIsEmpty() {
        when(sqsClient.receiveMessage(any(Consumer.class))).thenReturn(ReceiveMessageResponse.builder().build());

        listener.poll();

        verify(ingestionService, never()).ingest(any());
        verify(sqsClient, times(0)).deleteMessageBatch(any(Consumer.class));
    }

    @Test
    void acceptsSerializedEventsFromLegacyGateways() throws Exception {
        TelematicsEvent legacy = new TelematicsEvent("evt-legacy", "SN-1", "J. Doe", 1772431200, 1772460000, 20, 190.0, null);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(legacy);
        }
        receive(Message.builder().messageId("m-legacy").receiptHandle("rh-legacy")
                .body(Base64.getEncoder().encodeToString(bytes.toByteArray()))
                .messageAttributes(Map.of("format", attribute("java")))
                .build());

        listener.poll();

        verify(ingestionService, timeout(1000)).ingest(legacy);
    }

    @Test
    void rejectsMessageWithInvalidSignature() {
        receive(Message.builder().messageId("m-1").receiptHandle("rh-1").body(EVENT)
                .messageAttributes(Map.of("signature", attribute("not-a-valid-signature")))
                .build());

        listener.poll();

        verify(ingestionService, timeout(500).times(0)).ingest(any());
    }

    private static MessageAttributeValue attribute(String value) {
        return MessageAttributeValue.builder().dataType("String").stringValue(value).build();
    }

    private void receive(Message message) {
        when(sqsClient.receiveMessage(any(Consumer.class)))
                .thenReturn(ReceiveMessageResponse.builder().messages(message).build());
    }

    private static Message message(String id, String body) {
        return Message.builder().messageId(id).receiptHandle("rh-" + id).body(body).build();
    }
}
