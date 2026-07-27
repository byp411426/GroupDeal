package cn.byp.test.trigger;

import cn.byp.api.dto.DashboardDataResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.domain.dashboard.service.DashboardService;
import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.infrastructure.dao.IShopDao;
import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.po.Shop;
import cn.byp.infrastructure.dao.po.User;
import cn.byp.trigger.http.DashboardController;
import cn.byp.types.enums.ResponseCode;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 看板接口控制器测试
 */
public class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @Mock
    private IUserDao userDao;

    @Mock
    private IGoodsRepository goodsRepository;

    @Mock
    private IShopDao shopDao;

    @InjectMocks
    private DashboardController dashboardController;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void test_queryRealtimeData_success_returnsSuccessResponse() {
        DashboardDataEntity entity = DashboardDataEntity.builder()
                .statDate("20260724")
                .viewPv(100)
                .viewUv(80)
                .lockPv(30)
                .lockUv(25)
                .settlementPv(15)
                .settlementUv(12)
                .assistPv(50)
                .assistUv(40)
                .lockConversionRate(30.0)
                .settlementConversionRate(50.0)
                .build();
        when(dashboardService.queryRealtimeData("20260724")).thenReturn(entity);

        Response<DashboardDataResponseDTO> response = dashboardController.queryRealtimeData("20260724");

        assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertNotNull(response.getData());

        DashboardDataResponseDTO dto = response.getData();
        assertEquals("20260724", dto.getStatDate());
        assertEquals(100L, dto.getViewPv());
        assertEquals(80L, dto.getViewUv());
        assertEquals(30L, dto.getLockPv());
        assertEquals(25L, dto.getLockUv());
        assertEquals(15L, dto.getSettlementPv());
        assertEquals(12L, dto.getSettlementUv());
        assertEquals(50L, dto.getAssistPv());
        assertEquals(40L, dto.getAssistUv());
        assertEquals(30.0, dto.getLockConversionRate(), 0.001);
        assertEquals(50.0, dto.getSettlementConversionRate(), 0.001);
    }

    @Test
    public void test_queryRealtimeData_nullStatDate_returnsSuccessResponse() {
        DashboardDataEntity entity = DashboardDataEntity.builder()
                .statDate("20260724")
                .viewPv(0)
                .viewUv(0)
                .lockPv(0)
                .lockUv(0)
                .settlementPv(0)
                .settlementUv(0)
                .assistPv(0)
                .assistUv(0)
                .lockConversionRate(0.0)
                .settlementConversionRate(0.0)
                .build();
        when(dashboardService.queryRealtimeData(null)).thenReturn(entity);

        Response<DashboardDataResponseDTO> response = dashboardController.queryRealtimeData(null);

        assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertEquals("20260724", response.getData().getStatDate());
    }

    @Test
    public void test_queryRealtimeData_serviceThrowsException_returnsErrorResponse() {
        when(dashboardService.queryRealtimeData(anyString())).thenThrow(new RuntimeException("Redis connection failed"));

        Response<DashboardDataResponseDTO> response = dashboardController.queryRealtimeData("20260724");

        assertEquals(ResponseCode.UN_ERROR.getCode(), response.getCode());
        assertNull(response.getData());
    }

    @Test
    public void test_queryRealtimeData_zeroData_returnsSuccessResponse() {
        DashboardDataEntity entity = DashboardDataEntity.builder()
                .statDate("20260724")
                .viewPv(0)
                .viewUv(0)
                .lockPv(0)
                .lockUv(0)
                .settlementPv(0)
                .settlementUv(0)
                .assistPv(0)
                .assistUv(0)
                .lockConversionRate(0.0)
                .settlementConversionRate(0.0)
                .build();
        when(dashboardService.queryRealtimeData("20260724")).thenReturn(entity);

        Response<DashboardDataResponseDTO> response = dashboardController.queryRealtimeData("20260724");

        assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertEquals(0L, response.getData().getViewPv());
        assertEquals(0.0, response.getData().getLockConversionRate(), 0.001);
    }

    @Test
    public void test_queryRealtimeData_admin_readsPlatformScope() {
        when(userDao.queryUserByUserId("admin")).thenReturn(User.builder()
                .userId("admin").role("ADMIN").status(1).build());
        when(dashboardService.queryRealtimeData("20260727", null)).thenReturn(
                DashboardDataEntity.builder().statDate("20260727").scopeType("PLATFORM").build());

        Response<DashboardDataResponseDTO> response =
                dashboardController.queryRealtimeData("admin", "20260727");

        assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertEquals("PLATFORM", response.getData().getScopeType());
        assertEquals("全平台", response.getData().getScopeName());
        verify(dashboardService).queryRealtimeData("20260727", null);
    }

    @Test
    public void test_queryRealtimeData_merchant_readsBoundShopOnly() {
        when(userDao.queryUserByUserId("merchant01")).thenReturn(User.builder()
                .userId("merchant01").role("MERCHANT").status(1).build());
        when(goodsRepository.queryMerchantIdByUserId("merchant01")).thenReturn(1L);
        when(goodsRepository.queryShopIdByUserId("merchant01")).thenReturn(2001L);
        when(shopDao.queryByShopId(2001L)).thenReturn(Shop.builder()
                .shopId(2001L).shopName("乐拼旗舰店").build());
        when(dashboardService.queryRealtimeData("20260727", "shop:2001")).thenReturn(
                DashboardDataEntity.builder().statDate("20260727")
                        .scopeType("SHOP").scopeId(2001L).viewPv(8L).build());

        Response<DashboardDataResponseDTO> response =
                dashboardController.queryRealtimeData("merchant01", "20260727");

        assertEquals(ResponseCode.SUCCESS.getCode(), response.getCode());
        assertEquals("SHOP", response.getData().getScopeType());
        assertEquals(Long.valueOf(2001L), response.getData().getScopeId());
        assertEquals("乐拼旗舰店", response.getData().getScopeName());
        assertEquals(8L, response.getData().getViewPv());
    }

    @Test
    public void test_queryRealtimeData_regularUser_isDenied() {
        when(userDao.queryUserByUserId("buyer01")).thenReturn(User.builder()
                .userId("buyer01").role("USER").status(1).build());

        Response<DashboardDataResponseDTO> response =
                dashboardController.queryRealtimeData("buyer01", "20260727");

        assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), response.getCode());
        assertNull(response.getData());
    }

}
