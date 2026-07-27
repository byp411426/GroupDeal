package cn.byp.domain.trade.service;

/**
 * Mock 拼团数据刷新服务
 * <p>
 * 每 24 小时刷新进行中 mock 团的过期时间，防止被 TeamExpireJob 回收。
 */
public interface IMockDataService {

    /**
     * 刷新所有进行中 mock 团的过期时间
     *
     * @return 刷新的团数量
     */
    int refreshMockData();

    /**
     * 统计进行中 mock 团数量
     */
    int countMockInProgressTeams();
}
