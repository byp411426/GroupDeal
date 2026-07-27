package cn.byp.test.infrastructure;

import cn.byp.infrastructure.adapter.repository.DashboardRepository;
import cn.byp.infrastructure.redis.IRedisService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.redisson.api.RMap;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 看板仓库实现测试 - 验证 Redis Key 格式和读写操作
 */
public class DashboardRepositoryTest {

    @Mock
    private IRedisService redisService;

    @Mock
    private RMap<String, String> processedMap;

    @InjectMocks
    private DashboardRepository dashboardRepository;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // ==================== incrBehaviorPv ====================

    @Test
    public void test_incrBehaviorPv_correctKey() {
        dashboardRepository.incrBehaviorPv("20260724", "VIEW");
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:view");
    }

    @Test
    public void test_incrBehaviorPv_lowercasesBehaviorCode() {
        dashboardRepository.incrBehaviorPv("20260724", "SETTLEMENT");
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:settlement");
    }

    @Test
    public void test_incrBehaviorPv_allBehaviorTypes() {
        dashboardRepository.incrBehaviorPv("20260724", "VIEW");
        dashboardRepository.incrBehaviorPv("20260724", "LOCK");
        dashboardRepository.incrBehaviorPv("20260724", "SETTLEMENT");
        dashboardRepository.incrBehaviorPv("20260724", "ASSIST");

        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:view");
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:lock");
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:settlement");
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:assist");
    }

    // ==================== recordBehaviorUv ====================

    @Test
    public void test_recordBehaviorUv_correctKey() {
        dashboardRepository.recordBehaviorUv("20260724", "LOCK", "user001");
        verify(redisService).addToSet("groupdeal:dashboard:v2:20260724:uv:lock", "user001");
    }

    @Test
    public void test_recordBehaviorUv_lowercasesBehaviorCode() {
        dashboardRepository.recordBehaviorUv("20260724", "ASSIST", "user002");
        verify(redisService).addToSet("groupdeal:dashboard:v2:20260724:uv:assist", "user002");
    }

    // ==================== queryBehaviorPv ====================

    @Test
    public void test_queryBehaviorPv_nullValue_returnsZero() {
        when(redisService.getAtomicLong("groupdeal:dashboard:v2:20260724:pv:view")).thenReturn(null);

        long result = dashboardRepository.queryBehaviorPv("20260724", "VIEW");

        assertEquals(0L, result);
    }

    @Test
    public void test_queryBehaviorPv_validValue_returnsValue() {
        when(redisService.getAtomicLong("groupdeal:dashboard:v2:20260724:pv:lock")).thenReturn(42L);

        long result = dashboardRepository.queryBehaviorPv("20260724", "LOCK");

        assertEquals(42L, result);
    }

    @Test
    public void test_queryBehaviorPv_zeroValue_returnsZero() {
        when(redisService.getAtomicLong("groupdeal:dashboard:v2:20260724:pv:view")).thenReturn(0L);

        long result = dashboardRepository.queryBehaviorPv("20260724", "VIEW");

        assertEquals(0L, result);
    }

    // ==================== queryBehaviorUv ====================

    @Test
    public void test_queryBehaviorUv_callsGetSetSize() {
        when(redisService.getSetSize("groupdeal:dashboard:v2:20260724:uv:assist")).thenReturn(10L);

        long result = dashboardRepository.queryBehaviorUv("20260724", "ASSIST");

        assertEquals(10L, result);
    }

    @Test
    public void test_queryBehaviorUv_zeroSet_returnsZero() {
        when(redisService.getSetSize("groupdeal:dashboard:v2:20260724:uv:view")).thenReturn(0L);

        long result = dashboardRepository.queryBehaviorUv("20260724", "VIEW");

        assertEquals(0L, result);
    }

    // ==================== Key Format Consistency ====================

    @Test
    public void test_pvAndUvKeys_useSameDateFormat() {
        String statDate = "20260724";

        dashboardRepository.incrBehaviorPv(statDate, "VIEW");
        dashboardRepository.recordBehaviorUv(statDate, "VIEW", "user001");

        // Both PV and UV keys should use the same date and lowercase behavior code
        verify(redisService).incr("groupdeal:dashboard:v2:20260724:pv:view");
        verify(redisService).addToSet("groupdeal:dashboard:v2:20260724:uv:view", "user001");
    }

    @Test
    public void test_shopScope_usesIsolatedRedisKeys() {
        dashboardRepository.incrBehaviorPv("20260727", "VIEW", "shop:2001");
        dashboardRepository.recordBehaviorUv("20260727", "VIEW", "buyer01", "shop:2001");

        verify(redisService).incr("groupdeal:dashboard:v2:shop:2001:20260727:pv:view");
        verify(redisService).addToSet("groupdeal:dashboard:v2:shop:2001:20260727:uv:view", "buyer01");
    }

    @Test
    public void test_markMessageProcessed_isAtomic() {
        when(redisService.<String, String>getMap("groupdeal:dashboard:v2:processed:20260727"))
                .thenReturn(processedMap);
        when(processedMap.putIfAbsent("SETTLEMENT:order-1", "1")).thenReturn(null, "1");

        assertEquals(true, dashboardRepository.markMessageProcessed("20260727", "SETTLEMENT:order-1"));
        assertEquals(false, dashboardRepository.markMessageProcessed("20260727", "SETTLEMENT:order-1"));
    }

}
