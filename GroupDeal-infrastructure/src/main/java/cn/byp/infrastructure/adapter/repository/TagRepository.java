package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.tag.adapter.repository.ITagRepository;
import cn.byp.domain.tag.model.entity.CrowdTagsJobEntity;
import cn.byp.infrastructure.dao.ICrowdTagsDao;
import cn.byp.infrastructure.dao.ICrowdTagsDetailDao;
import cn.byp.infrastructure.dao.ICrowdTagsJobDao;
import cn.byp.infrastructure.dao.po.CrowdTags;
import cn.byp.infrastructure.dao.po.CrowdTagsDetail;
import cn.byp.infrastructure.dao.po.CrowdTagsJob;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import org.redisson.api.RBitSet;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;



/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 人群标签仓储
 * @create 2024-12-28 13:12
 */
@Repository
public class TagRepository implements ITagRepository {

    @Resource
    private ICrowdTagsDao crowdTagsDao;
    @Resource
    private ICrowdTagsDetailDao crowdTagsDetailDao;
    @Resource
    private ICrowdTagsJobDao crowdTagsJobDao;

    @Resource
    private IRedisService redisService;

    @Override
    //查询人群标签任务，请求的是标签ID和批次ID封装为对象去查询，这里可以直接使用标签和批次ID查询吗，感觉只传一个对象方便
    public CrowdTagsJobEntity queryCrowdTagsJobEntity(String tagId, String batchId) {
        CrowdTagsJob crowdTagsJobReq = new CrowdTagsJob();
        crowdTagsJobReq.setTagId(tagId);
        crowdTagsJobReq.setBatchId(batchId);

        CrowdTagsJob crowdTagsJobRes = crowdTagsJobDao.queryCrowdTagsJob(crowdTagsJobReq);
        if (null == crowdTagsJobRes) return null;

        return CrowdTagsJobEntity.builder()
                .tagType(crowdTagsJobRes.getTagType())
                .tagRule(crowdTagsJobRes.getTagRule())
                .statStartTime(crowdTagsJobRes.getStatStartTime())
                .statEndTime(crowdTagsJobRes.getStatEndTime())
                .build();
    }

    @Override
    public void addCrowdTagsUserId(String tagId, String userId) {
        CrowdTagsDetail crowdTagsDetailReq = new CrowdTagsDetail();
        crowdTagsDetailReq.setTagId(tagId);
        crowdTagsDetailReq.setUserId(userId);

        try {
            crowdTagsDetailDao.addCrowdTagsUserId(crowdTagsDetailReq);
        } catch (DuplicateKeyException ignore) {
            // 忽略唯一索引冲突
        }

        // 获取BitSet - 无论数据库插入是否成功，都更新Redis
        RBitSet bitSet = redisService.getBitSet(tagId);
        bitSet.set(redisService.getIndexFromUserId(userId), true);
    }

    @Override
    public void updateCrowdTagsStatistics(String tagId, int count) {
        CrowdTags crowdTagsReq = new CrowdTags();
        crowdTagsReq.setTagId(tagId);
        crowdTagsReq.setStatistics(count);

        crowdTagsDao.updateCrowdTagsStatistics(crowdTagsReq);
    }

}
