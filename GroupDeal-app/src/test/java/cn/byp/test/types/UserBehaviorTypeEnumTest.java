package cn.byp.test.types;

import cn.byp.types.enums.UserBehaviorTypeEnum;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * 用户行为类型枚举测试
 */
public class UserBehaviorTypeEnumTest {

    @Test
    public void test_valuesCount() {
        assertEquals(4, UserBehaviorTypeEnum.values().length);
    }

    @Test
    public void test_allBehaviorsExist() {
        assertNotNull(UserBehaviorTypeEnum.valueOf("VIEW"));
        assertNotNull(UserBehaviorTypeEnum.valueOf("LOCK"));
        assertNotNull(UserBehaviorTypeEnum.valueOf("SETTLEMENT"));
        assertNotNull(UserBehaviorTypeEnum.valueOf("ASSIST"));
    }

    @Test
    public void test_codesCorrect() {
        assertEquals("VIEW", UserBehaviorTypeEnum.VIEW.getCode());
        assertEquals("LOCK", UserBehaviorTypeEnum.LOCK.getCode());
        assertEquals("SETTLEMENT", UserBehaviorTypeEnum.SETTLEMENT.getCode());
        assertEquals("ASSIST", UserBehaviorTypeEnum.ASSIST.getCode());
    }

    @Test
    public void test_descNotNull() {
        for (UserBehaviorTypeEnum type : UserBehaviorTypeEnum.values()) {
            assertNotNull(type.getCode());
            assertNotNull(type.getDesc());
        }
    }

    @Test
    public void test_descContent() {
        assertEquals("商品浏览", UserBehaviorTypeEnum.VIEW.getDesc());
        assertEquals("锁单", UserBehaviorTypeEnum.LOCK.getDesc());
        assertEquals("结算成团", UserBehaviorTypeEnum.SETTLEMENT.getDesc());
        assertEquals("邀请助力", UserBehaviorTypeEnum.ASSIST.getDesc());
    }

}
