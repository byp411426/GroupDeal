package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.goods.adapter.repository.IGoodsSearchRepository;
import cn.byp.domain.goods.model.entity.SpuEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * ES 未启用或实现缺失时的降级空实现，保证上架主流程不受影响。
 */
@Slf4j
@Repository
@ConditionalOnMissingBean(IGoodsSearchRepository.class)
public class NoOpGoodsSearchRepository implements IGoodsSearchRepository {

    @Override
    public boolean indexGoods(SpuEntity spuEntity) {
        log.debug("elasticsearch disabled, skip index spuId:{}", spuEntity == null ? null : spuEntity.getSpuId());
        return false;
    }

    @Override
    public void deleteGoods(Long spuId) {
        log.debug("elasticsearch disabled, skip delete spuId:{}", spuId);
    }

    @Override
    public List<SpuEntity> search(String keyword, int page, int size) {
        return Collections.emptyList();
    }
}
