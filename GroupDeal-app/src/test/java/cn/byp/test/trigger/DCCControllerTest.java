package cn.byp.test.trigger;

import cn.byp.api.IDCCService;
import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.activity.service.IIndexGroupBuyMarketService;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;



/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 动态配置管理测试
 * @create 2025-01-03 19:43
 */
@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
public class DCCControllerTest {

    @Resource
    private IDCCService dccService;

    @Resource
    private IIndexGroupBuyMarketService indexGroupBuyMarketService;

    @Before
    public void resetDccBeforeTest() throws InterruptedException {
        setDowngradeSwitch("0");
    }

    @After
    public void resetDccAfterTest() throws InterruptedException {
        setDowngradeSwitch("0");
    }

    @Test
    public void test_updateConfig() throws InterruptedException {
        // 动态调整配置
        setDowngradeSwitch("1");
    }

    @Test
    public void test_updateConfig2indexMarketTrial() throws Exception {
//        // 动态调整配置
//        dccService.updateConfig("downgradeSwitch", "1");
//        // 超时等待异步
//        Thread.sleep(1000);

        // 营销验证
        MarketProductEntity marketProductEntity = new MarketProductEntity();
        marketProductEntity.setUserId("xiaofuge");
        marketProductEntity.setSource("s01");
        marketProductEntity.setChannel("c01");
        marketProductEntity.setGoodsId("9890001");
        int lastTwoNums = Math.abs("xiaofuge".hashCode()) % 100;
        log.info("用户ID的哈希码最后两位:{}", lastTwoNums);

        TrialBalanceEntity trialBalanceEntity = indexGroupBuyMarketService.indexMarketTrial(marketProductEntity);
        log.info("请求参数:{}", JSON.toJSONString(marketProductEntity));
        log.info("返回结果:{}", JSON.toJSONString(trialBalanceEntity));
    }

    private void setDowngradeSwitch(String value) throws InterruptedException {
        dccService.updateConfig("downgradeSwitch", value);
        // DCC 通过 Redis 发布订阅更新本地字段，等待监听线程完成切换。
        Thread.sleep(100);
    }

}
