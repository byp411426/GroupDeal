package cn.byp.test.infrastructure.dao;


import cn.byp.infrastructure.dao.IGroupBuyDiscountDao;

import cn.byp.infrastructure.dao.po.GroupBuyDiscount;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.List;

@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
public class GroupBuyDiscountDaoTest {

    @Resource
    private IGroupBuyDiscountDao groupBuyDiscountDao;

    @Test
    public void testQueryGroupBuyDiscountList() {
        List<GroupBuyDiscount> groupBuyDiscounts = groupBuyDiscountDao.queryGroupBuyDiscountList();
        log.info("测试结果：groupBuyActivities={}", JSON.toJSONString(groupBuyDiscounts));
    }

}
