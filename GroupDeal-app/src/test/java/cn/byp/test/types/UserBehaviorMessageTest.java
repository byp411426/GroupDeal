package cn.byp.test.types;

import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 用户行为埋点消息测试
 */
public class UserBehaviorMessageTest {

    @Test
    public void test_builder_createsCorrectObject() {
        Date now = new Date();
        UserBehaviorMessage msg = UserBehaviorMessage.builder()
                .messageId("msg001")
                .userId("user001")
                .behaviorType("VIEW")
                .goodsId("goods001")
                .merchantId(1L)
                .shopId(2001L)
                .activityId(100123L)
                .teamId("team001")
                .source("s01")
                .channel("c01")
                .occurTime(now)
                .build();

        assertEquals("msg001", msg.getMessageId());
        assertEquals("user001", msg.getUserId());
        assertEquals("VIEW", msg.getBehaviorType());
        assertEquals("goods001", msg.getGoodsId());
        assertEquals(Long.valueOf(1L), msg.getMerchantId());
        assertEquals(Long.valueOf(2001L), msg.getShopId());
        assertEquals(Long.valueOf(100123L), msg.getActivityId());
        assertEquals("team001", msg.getTeamId());
        assertEquals("s01", msg.getSource());
        assertEquals("c01", msg.getChannel());
        assertEquals(now, msg.getOccurTime());
    }

    @Test
    public void test_jsonRoundTrip_allFields() {
        Date now = new Date();
        UserBehaviorMessage original = UserBehaviorMessage.builder()
                .messageId("msg002")
                .userId("user002")
                .behaviorType("LOCK")
                .goodsId("goods002")
                .merchantId(2L)
                .shopId(2002L)
                .activityId(200456L)
                .teamId("team002")
                .source("s02")
                .channel("c02")
                .occurTime(now)
                .build();

        String json = JSON.toJSONString(original);
        UserBehaviorMessage parsed = JSON.parseObject(json, UserBehaviorMessage.class);

        assertEquals(original.getMessageId(), parsed.getMessageId());
        assertEquals(original.getUserId(), parsed.getUserId());
        assertEquals(original.getBehaviorType(), parsed.getBehaviorType());
        assertEquals(original.getGoodsId(), parsed.getGoodsId());
        assertEquals(original.getMerchantId(), parsed.getMerchantId());
        assertEquals(original.getShopId(), parsed.getShopId());
        assertEquals(original.getActivityId(), parsed.getActivityId());
        assertEquals(original.getTeamId(), parsed.getTeamId());
        assertEquals(original.getSource(), parsed.getSource());
        assertEquals(original.getChannel(), parsed.getChannel());
    }

    @Test
    public void test_jsonRoundTrip_nullFields() {
        UserBehaviorMessage original = UserBehaviorMessage.builder()
                .messageId("msg003")
                .userId("user003")
                .behaviorType("ASSIST")
                .build();

        String json = JSON.toJSONString(original);
        UserBehaviorMessage parsed = JSON.parseObject(json, UserBehaviorMessage.class);

        assertEquals("msg003", parsed.getMessageId());
        assertEquals("user003", parsed.getUserId());
        assertEquals("ASSIST", parsed.getBehaviorType());
        assertNull(parsed.getGoodsId());
        assertNull(parsed.getActivityId());
        assertNull(parsed.getTeamId());
    }

    @Test
    public void test_settersAndGetters() {
        UserBehaviorMessage msg = new UserBehaviorMessage();
        msg.setMessageId("msg004");
        msg.setUserId("user004");
        msg.setBehaviorType("SETTLEMENT");

        assertEquals("msg004", msg.getMessageId());
        assertEquals("user004", msg.getUserId());
        assertEquals("SETTLEMENT", msg.getBehaviorType());
    }

}
