package cn.byp.test.trigger;

import cn.byp.domain.dashboard.service.IDashboardService;
import cn.byp.trigger.kafka.UserBehaviorKafkaListener;
import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 用户行为 Kafka 消费者测试
 */
public class UserBehaviorKafkaListenerTest {

    @Mock
    private IDashboardService dashboardService;

    @InjectMocks
    private UserBehaviorKafkaListener listener;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void test_onMessage_validJson_callsRecordBehavior() {
        UserBehaviorMessage message = UserBehaviorMessage.builder()
                .messageId("msg001")
                .userId("user001")
                .behaviorType("VIEW")
                .goodsId("goods001")
                .dataType("REAL")
                .build();
        String json = JSON.toJSONString(message);

        listener.onMessage(json);

        verify(dashboardService).recordBehavior(org.mockito.ArgumentMatchers.argThat(
                item -> "user001".equals(item.getUserId()) && "VIEW".equals(item.getBehaviorType())));
    }

    @Test
    public void test_onMessage_allBehaviorTypes() {
        String[] behaviorTypes = {"VIEW", "LOCK", "SETTLEMENT", "ASSIST"};

        for (String behaviorType : behaviorTypes) {
            UserBehaviorMessage message = UserBehaviorMessage.builder()
                    .messageId("msg_" + behaviorType)
                    .userId("user_" + behaviorType)
                    .behaviorType(behaviorType)
                    .dataType("REAL")
                    .build();
            listener.onMessage(JSON.toJSONString(message));
        }

        for (String behaviorType : behaviorTypes) {
            verify(dashboardService).recordBehavior(org.mockito.ArgumentMatchers.argThat(
                    item -> ("user_" + behaviorType).equals(item.getUserId())
                            && behaviorType.equals(item.getBehaviorType())));
        }
    }

    @Test
    public void test_onMessage_invalidJson_doesNotThrow() {
        // Invalid JSON should be caught, not propagated
        listener.onMessage("not a valid json string");

        verifyNoInteractions(dashboardService);
    }

    @Test
    public void test_onMessage_emptyJson_doesNotThrow() {
        listener.onMessage("{}");

        verify(dashboardService).recordBehavior(org.mockito.ArgumentMatchers.any(UserBehaviorMessage.class));
    }

    @Test
    public void test_onMessage_nullUserId_callsRecordBehavior() {
        UserBehaviorMessage message = UserBehaviorMessage.builder()
                .messageId("msg002")
                .userId(null)
                .behaviorType("LOCK")
                .build();
        String json = JSON.toJSONString(message);

        listener.onMessage(json);

        verify(dashboardService).recordBehavior(org.mockito.ArgumentMatchers.argThat(
                item -> item.getUserId() == null && "LOCK".equals(item.getBehaviorType())));
    }

    @Test
    public void test_onMessage_nullBody_doesNotThrow() {
        listener.onMessage(null);

        verifyNoInteractions(dashboardService);
    }

}
