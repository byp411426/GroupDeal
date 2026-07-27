package cn.byp.domain.trade.service;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * Mock 拼团数据刷新服务实现
 * <p>
 * 将进行中 mock 团（is_mock=1, status=0）的 valid_end_time 和
 * 对应订单明细的 end_time 统一刷新到 25 小时后。
 */
@Slf4j
@Service
public class MockDataService implements IMockDataService {

    @Resource
    private ITradeRepository tradeRepository;

    @Override
    public int refreshMockData() {
        // 新过期时间 = 当前时间 + 25 小时（比 24h 多 1 小时余量）
        Date validEndTime = new Date(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(25));

        int teamCount = tradeRepository.refreshMockInProgressTeamValidity(validEndTime);
        int orderCount = tradeRepository.refreshMockOrderListEndTime(validEndTime);

        log.info("Mock数据刷新完成 teams:{}, orders:{}", teamCount, orderCount);
        return teamCount;
    }

    @Override
    public int countMockInProgressTeams() {
        return tradeRepository.countMockInProgressTeams();
    }
}
