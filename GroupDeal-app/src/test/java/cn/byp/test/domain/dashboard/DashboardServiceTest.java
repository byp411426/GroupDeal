package cn.byp.test.domain.dashboard;

import cn.byp.domain.dashboard.adapter.repository.IDashboardRepository;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.domain.dashboard.service.DashboardService;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import cn.byp.types.mq.UserBehaviorMessage;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 看板服务测试
 */
public class DashboardServiceTest {

    @Mock
    private IDashboardRepository repository;

    @InjectMocks
    private DashboardService dashboardService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // ==================== recordBehavior ====================

    @Test
    public void test_recordBehavior_nullUserId_doesNothing() {
        dashboardService.recordBehavior(null, "VIEW");
        verifyNoInteractions(repository);
    }

    @Test
    public void test_recordBehavior_emptyUserId_doesNothing() {
        dashboardService.recordBehavior("", "VIEW");
        verifyNoInteractions(repository);
    }

    @Test
    public void test_recordBehavior_blankUserId_doesNothing() {
        dashboardService.recordBehavior("   ", "VIEW");
        verifyNoInteractions(repository);
    }

    @Test
    public void test_recordBehavior_nullBehaviorCode_doesNothing() {
        dashboardService.recordBehavior("user001", null);
        verifyNoInteractions(repository);
    }

    @Test
    public void test_recordBehavior_emptyBehaviorCode_doesNothing() {
        dashboardService.recordBehavior("user001", "");
        verifyNoInteractions(repository);
    }

    @Test
    public void test_recordBehavior_validInput_callsRepository() {
        dashboardService.recordBehavior("user001", "VIEW");

        verify(repository).incrBehaviorPv(anyString(), eq("VIEW"));
        verify(repository).recordBehaviorUv(anyString(), eq("VIEW"), eq("user001"));
    }

    @Test
    public void test_recordBehavior_allBehaviorTypes() {
        dashboardService.recordBehavior("user001", "VIEW");
        dashboardService.recordBehavior("user002", "LOCK");
        dashboardService.recordBehavior("user003", "SETTLEMENT");
        dashboardService.recordBehavior("user004", "ASSIST");

        verify(repository).incrBehaviorPv(anyString(), eq("VIEW"));
        verify(repository).incrBehaviorPv(anyString(), eq("LOCK"));
        verify(repository).incrBehaviorPv(anyString(), eq("SETTLEMENT"));
        verify(repository).incrBehaviorPv(anyString(), eq("ASSIST"));
    }

    @Test
    public void test_recordBehavior_message_recordsPlatformMerchantAndShopScopes() {
        when(repository.markMessageProcessed(anyString(), eq("msg-scope-1"))).thenReturn(true);
        UserBehaviorMessage message = UserBehaviorMessage.builder()
                .messageId("msg-scope-1")
                .userId("buyer01")
                .behaviorType("LOCK")
                .dataType("REAL")
                .merchantId(1L)
                .shopId(2001L)
                .occurTime(new Date())
                .build();

        dashboardService.recordBehavior(message);

        verify(repository).incrBehaviorPv(anyString(), eq("LOCK"));
        verify(repository).incrBehaviorPv(anyString(), eq("LOCK"), eq("merchant:1"));
        verify(repository).incrBehaviorPv(anyString(), eq("LOCK"), eq("shop:2001"));
        verify(repository).recordBehaviorUv(anyString(), eq("LOCK"), eq("buyer01"), eq("shop:2001"));
    }

    @Test
    public void test_recordBehavior_duplicateMessage_doesNotCountAgain() {
        when(repository.markMessageProcessed(anyString(), eq("SETTLEMENT:order-1"))).thenReturn(false);
        UserBehaviorMessage message = UserBehaviorMessage.builder()
                .messageId("SETTLEMENT:order-1")
                .userId("buyer01")
                .behaviorType("SETTLEMENT")
                .dataType("REAL")
                .occurTime(new Date())
                .build();

        dashboardService.recordBehavior(message);

        verify(repository, never()).incrBehaviorPv(anyString(), anyString());
    }

    // ==================== queryRealtimeData ====================

    @Test
    public void test_queryRealtimeData_nullDate_usesToday() {
        when(repository.queryBehaviorPv(anyString(), anyString())).thenReturn(0L);
        when(repository.queryBehaviorUv(anyString(), anyString())).thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData(null);

        assertNotNull(entity);
        assertNotNull(entity.getStatDate());
        assertEquals(8, entity.getStatDate().length());
        assertEquals(0L, entity.getViewPv());
        assertEquals(0.0, entity.getLockConversionRate(), 0.001);
        assertEquals(0.0, entity.getSettlementConversionRate(), 0.001);
    }

    @Test
    public void test_queryRealtimeData_specificDate_returnsData() {
        String statDate = "20260724";
        when(repository.queryBehaviorPv(eq(statDate), anyString())).thenReturn(0L);
        when(repository.queryBehaviorUv(eq(statDate), anyString())).thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);

        assertEquals("20260724", entity.getStatDate());
    }

    @Test
    public void test_queryRealtimeData_conversionRate_calculation() {
        String statDate = "20260724";
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.VIEW.getCode()))).thenReturn(100L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.LOCK.getCode()))).thenReturn(30L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.SETTLEMENT.getCode()))).thenReturn(15L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.ASSIST.getCode()))).thenReturn(50L);
        when(repository.queryBehaviorUv(anyString(), anyString())).thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);

        // lockConversionRate = 30/100 = 30.0%
        assertEquals(30.0, entity.getLockConversionRate(), 0.001);
        // settlementConversionRate = 15/30 = 50.0%
        assertEquals(50.0, entity.getSettlementConversionRate(), 0.001);
    }

    @Test
    public void test_queryRealtimeData_zeroDenominator_conversionRateZero() {
        String statDate = "20260724";
        when(repository.queryBehaviorPv(anyString(), anyString())).thenReturn(0L);
        when(repository.queryBehaviorUv(anyString(), anyString())).thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);

        assertEquals(0.0, entity.getLockConversionRate(), 0.001);
        assertEquals(0.0, entity.getSettlementConversionRate(), 0.001);
    }

    @Test
    public void test_queryRealtimeData_allFieldsPopulated() {
        String statDate = "20260724";
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.VIEW.getCode()))).thenReturn(200L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.LOCK.getCode()))).thenReturn(80L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.SETTLEMENT.getCode()))).thenReturn(40L);
        when(repository.queryBehaviorPv(eq(statDate), eq(UserBehaviorTypeEnum.ASSIST.getCode()))).thenReturn(60L);
        when(repository.queryBehaviorUv(eq(statDate), eq(UserBehaviorTypeEnum.VIEW.getCode()))).thenReturn(150L);
        when(repository.queryBehaviorUv(eq(statDate), eq(UserBehaviorTypeEnum.LOCK.getCode()))).thenReturn(60L);
        when(repository.queryBehaviorUv(eq(statDate), eq(UserBehaviorTypeEnum.SETTLEMENT.getCode()))).thenReturn(30L);
        when(repository.queryBehaviorUv(eq(statDate), eq(UserBehaviorTypeEnum.ASSIST.getCode()))).thenReturn(45L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);

        assertEquals("20260724", entity.getStatDate());
        assertEquals(200L, entity.getViewPv());
        assertEquals(150L, entity.getViewUv());
        assertEquals(80L, entity.getLockPv());
        assertEquals(60L, entity.getLockUv());
        assertEquals(40L, entity.getSettlementPv());
        assertEquals(30L, entity.getSettlementUv());
        assertEquals(60L, entity.getAssistPv());
        assertEquals(45L, entity.getAssistUv());
    }

    @Test
    public void test_queryRealtimeData_blankDate_usesToday() {
        when(repository.queryBehaviorPv(anyString(), anyString())).thenReturn(0L);
        when(repository.queryBehaviorUv(anyString(), anyString())).thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData("");

        assertNotNull(entity.getStatDate());
        assertEquals(8, entity.getStatDate().length());
    }

    @Test
    public void test_queryRealtimeData_shopScope_usesScopedRepositoryKeys() {
        when(repository.queryBehaviorPv(eq("20260727"), org.mockito.ArgumentMatchers.anyString(), eq("shop:2001")))
                .thenAnswer(invocation -> "VIEW".equals(invocation.getArgument(1)) ? 12L : 0L);
        when(repository.queryBehaviorUv(eq("20260727"), org.mockito.ArgumentMatchers.anyString(), eq("shop:2001")))
                .thenReturn(0L);

        DashboardDataEntity entity = dashboardService.queryRealtimeData("20260727", "shop:2001");

        assertEquals("SHOP", entity.getScopeType());
        assertEquals(Long.valueOf(2001L), entity.getScopeId());
        assertEquals(12L, entity.getViewPv());
    }

}
