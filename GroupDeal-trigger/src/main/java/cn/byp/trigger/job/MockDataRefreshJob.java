package cn.byp.trigger.job;

import cn.byp.domain.trade.service.IMockDataService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Mock 拼团数据刷新定时任务
 * <p>
 * 每 24 小时执行一次，刷新进行中 mock 团的过期时间，
 * 防止被 TeamExpireJob 回收导致 mock 数据消失。
 * <p>
 * 配合 SQL 脚本 docs/dev-ops/mysql/sql/2026-07-24-mock-data-refresh.sql 使用。
 */
@Slf4j
@Service
public class MockDataRefreshJob {

    @Resource
    private IMockDataService mockDataService;

    @Scheduled(cron = "${group-buy.job.mock-refresh.cron:0 0 3 * * ?}")
    public void exec() {
        try {
            int mockCount = mockDataService.countMockInProgressTeams();
            if (mockCount == 0) {
                log.warn("定时任务-Mock数据刷新: 未找到进行中mock团，请执行SQL脚本 2026-07-24-mock-data-refresh.sql 初始化mock数据");
                return;
            }

            int refreshed = mockDataService.refreshMockData();
            log.info("定时任务-Mock数据刷新完成 mockTeams:{}, refreshed:{}", mockCount, refreshed);
        } catch (Exception e) {
            log.error("定时任务-Mock数据刷新失败", e);
        }
    }
}
