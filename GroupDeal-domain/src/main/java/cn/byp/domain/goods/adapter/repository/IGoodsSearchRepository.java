package cn.byp.domain.goods.adapter.repository;

import cn.byp.domain.goods.model.entity.SpuEntity;

import java.util.List;

/**
 * 商品搜索仓储端口（Elasticsearch 读模型）
 */
public interface IGoodsSearchRepository {

    boolean indexGoods(SpuEntity spuEntity);

    void deleteGoods(Long spuId);

    List<SpuEntity> search(String keyword, int page, int size);
}
