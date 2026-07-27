package cn.byp.domain.tag.service;

import cn.byp.domain.tag.adapter.repository.ITagRepository;
import cn.byp.domain.tag.model.entity.CrowdTagsJobEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


import java.util.ArrayList;
import java.util.List;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥ITagServiceTest
 * @description 人群标签服务
 * @create 2024-12-28 12:51
 */
@Slf4j
@Service
public class TagService implements ITagService {

    @Resource
    private ITagRepository repository;

    @Override
    public void execTagBatchJob(String tagId, String batchId) {
        log.info("人群标签批次任务 tagId:{} batchId:{}", tagId, batchId);

        // 1. 查询批次任务
        CrowdTagsJobEntity crowdTagsJobEntity = repository.queryCrowdTagsJobEntity(tagId, batchId);

        // 2. 采集用户数据 - 这部分需要采集用户的消费类数据，后续有用户发起拼单后再处理。

        // 3. 数据写入记录
        List<String> userIdList = new ArrayList<String>() {{
            add("xiaofuge01");
            add("xiaofuge02");
            add("xiaofuge03");
            add("xiaofuge04");
            add("xiaofuge05");
            add("xiaofuge06");
            add("xiaofuge07");
            add("xiaofuge08");
            add("xiaofuge09");
            add("xiaofuge10");
            add("xiaofuge11");
            add("xiaofuge12");
            add("xiaofuge13");
            add("xiaofuge14");
            add("xiaofuge15");
            add("xiaofuge16");
            add("xiaofuge17");
            add("xiaofuge18");
            add("xiaofuge19");
            add("xiaofuge20");
            add("liergou");
            add("xfg01");
            add("xfg02");
            add("xfg03");
            add("xfg04");
        }};

        // 4. 一般人群标签的处理在公司中，会有专门的数据数仓团队通过脚本方式写入到数据库，就不用这样一个个或者批次来写。
        for (String userId : userIdList) {
            repository.addCrowdTagsUserId(tagId, userId);
        }

        // 5. 更新人群标签统计量
        repository.updateCrowdTagsStatistics(tagId, userIdList.size());
    }

}
