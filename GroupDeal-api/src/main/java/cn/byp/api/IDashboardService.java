package cn.byp.api;

import cn.byp.api.dto.DashboardDataResponseDTO;
import cn.byp.api.response.Response;

/**
 * 实时数据看板服务
 */
public interface IDashboardService {

    /**
     * 查询实时看板数据
     *
     * @param userId 当前登录用户
     * @param statDate 统计日期 yyyyMMdd，为空则查今天
     */
    Response<DashboardDataResponseDTO> queryRealtimeData(String userId, String statDate);

}
