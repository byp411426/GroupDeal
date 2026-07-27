package cn.byp.test.trigger;

import cn.byp.trigger.kafka.UserBehaviorEventPublisher;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 用户行为埋点事件发布器测试
 */
public class UserBehaviorEventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private UserBehaviorEventPublisher publisher;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void test_publish_nullUserId_doesNothing() {
        publisher.publish(null, "VIEW", "goods001", 100123L, "team001", "s01", "c01");

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    public void test_publish_emptyUserId_doesNothing() {
        publisher.publish("", "VIEW", "goods001", 100123L, "team001", "s01", "c01");

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    public void test_publish_blankUserId_doesNothing() {
        publisher.publish("   ", "VIEW", "goods001", 100123L, "team001", "s01", "c01");

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    public void test_publish_validData_sendsToKafka() {
        publisher.publish("user001", "VIEW", "goods001", 100123L, "team001", "s01", "c01");

        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user001"), anyString());
    }

    @Test
    public void test_publish_nullOptionalFields_sendsToKafka() {
        publisher.publish("user002", "LOCK", null, null, null, null, null);

        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user002"), anyString());
    }

    @Test
    public void test_publish_kafkaThrowsException_swallowed() {
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Kafka broker unavailable"));

        // Should not throw - fire and forget pattern
        publisher.publish("user003", "LOCK", "goods001", 100123L, null, "s01", "c01");

        // Verify send was attempted
        verify(kafkaTemplate).send(anyString(), anyString(), anyString());
    }

    @Test
    public void test_publish_allBehaviorTypes() {
        publisher.publish("user001", "VIEW", "goods001", null, null, "s01", "c01");
        publisher.publish("user002", "LOCK", "goods002", 100123L, null, "s01", "c01");
        publisher.publish("user003", "SETTLEMENT", null, null, null, "s01", "c01");
        publisher.publish("user004", "ASSIST", null, 200456L, "team001", null, null);

        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user001"), anyString());
        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user002"), anyString());
        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user003"), anyString());
        verify(kafkaTemplate).send(eq("groupdeal.user.behavior.log"), eq("user004"), anyString());
    }

}
