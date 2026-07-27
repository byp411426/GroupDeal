package cn.byp.domain.goods.service;

import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.domain.goods.adapter.repository.IGoodsSearchRepository;
import cn.byp.domain.goods.model.entity.CategoryEntity;
import cn.byp.domain.goods.model.entity.GoodsDetailEntity;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.domain.goods.model.GoodsSearchText;
import cn.byp.domain.goods.model.GoodsSearchQueryExpander;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品服务实现（MySQL 主库 + ES 搜索读模型）
 *
 * @author linnuo
 */
@Slf4j
@Service
public class GoodsService implements IGoodsService {

    @Resource
    private IGoodsRepository goodsRepository;

    @Resource
    private IGoodsSearchRepository goodsSearchRepository;

    @Override
    public List<SpuEntity> listGoods(int page, int size) {
        if (page < 1) page = 1;
        if (size < 1 || size > 50) size = 20;
        return goodsRepository.queryOnSaleList(page, size);
    }

    @Override
    public List<SpuEntity> listGoodsByCategory(Long categoryId, int page, int size) {
        if (page < 1) page = 1;
        if (size < 1 || size > 50) size = 20;
        return goodsRepository.queryOnSaleListByCategory(categoryId, page, size);
    }

    @Override
    public GoodsDetailEntity getGoodsDetail(Long spuId) {
        return goodsRepository.queryGoodsDetail(spuId);
    }

    @Override
    public List<CategoryEntity> getCategoryTree() {
        List<CategoryEntity> allCategories = goodsRepository.queryAllCategories();
        return buildCategoryTree(allCategories);
    }

    @Override
    public int countOnSale() {
        return goodsRepository.countOnSale();
    }

    @Override
    public int countByCategoryId(Long categoryId) {
        return goodsRepository.countByCategoryId(categoryId);
    }

    /**
     * 将扁平分类列表构建为树形结构
     */
    private List<CategoryEntity> buildCategoryTree(List<CategoryEntity> allCategories) {
        if (allCategories == null || allCategories.isEmpty()) {
            return new ArrayList<>();
        }

        // 按父ID分组
        Map<Long, List<CategoryEntity>> parentMap = allCategories.stream()
                .collect(Collectors.groupingBy(CategoryEntity::getParentId));

        // 为每个分类设置子分类
        for (CategoryEntity category : allCategories) {
            List<CategoryEntity> children = parentMap.get(category.getCategoryId());
            category.setChildren(children != null ? children : new ArrayList<>());
        }

        // 返回一级分类（parentId=0）
        return parentMap.getOrDefault(0L, new ArrayList<>());
    }

    // ==================== P2-2: 商家端写操作 ====================

    @Override
    public List<SpuEntity> listMerchantGoods(String merchantUserId, int page, int size) {
        if (page < 1) page = 1;
        if (size < 1 || size > 100) size = 50;
        if (merchantUserId == null) {
            // 平台视角：查全部商家商品
            return goodsRepository.queryGoodsByMerchantId(null, page, size);
        }
        Long merchantId = goodsRepository.queryMerchantIdByUserId(merchantUserId);
        if (merchantId == null) {
            // 商家账号未绑定商家主体，返回空列表而不是全量数据
            return new ArrayList<>();
        }
        return goodsRepository.queryGoodsByMerchantId(merchantId, page, size);
    }

    @Override
    public Long createGoods(Map<String, Object> params, String userId) {
        // 生成SPU ID（雪花ID简化版：时间戳+随机）
        long spuId = System.currentTimeMillis() * 1000 + (long)(Math.random() * 1000);
        long skuId = spuId + 90000;
        String skuCode = String.valueOf(spuId);

        // 商品归属：取商家账号绑定的商家/店铺，未绑定时落到默认商家1/店铺2001
        Long merchantId = goodsRepository.queryMerchantIdByUserId(userId);
        Long shopId = goodsRepository.queryShopIdByUserId(userId);

        Map<String, Object> spuData = new HashMap<>();
        spuData.put("spuId", spuId);
        spuData.put("merchantId", merchantId != null ? merchantId : 1L);
        spuData.put("shopId", shopId != null ? shopId : 2001L);
        spuData.put("categoryId", params.get("categoryId"));
        spuData.put("brandName", params.get("brandName"));
        spuData.put("goodsName", params.get("goodsName"));
        spuData.put("subTitle", params.get("subTitle"));
        spuData.put("mainImage", params.get("mainImage"));
        spuData.put("description", params.get("description"));
        spuData.put("sourceType", "MANUAL");
        spuData.put("status", "ON_SALE");
        spuData.put("recommendWeight", 0);
        goodsRepository.insertGoodsSpu(spuData);

        // 插入SKU
        Map<String, Object> skuData = new HashMap<>();
        skuData.put("skuId", skuId);
        skuData.put("spuId", spuId);
        skuData.put("skuCode", skuCode);
        skuData.put("skuName", params.get("goodsName"));
        skuData.put("originalPrice", params.get("originalPrice"));
        skuData.put("salePrice", params.get("groupPrice"));
        skuData.put("groupPrice", params.get("groupPrice"));
        skuData.put("stock", params.get("stock"));
        skuData.put("isDefault", 1);
        goodsRepository.insertGoodsSku(skuData);

        // 插入图片
        if (params.get("mainImage") != null) {
            goodsRepository.insertGoodsImage(spuId, (String) params.get("mainImage"), 0);
        }

        // 插入legacy sku桥接
        goodsRepository.insertLegacySku(skuCode, (String) params.get("goodsName"));
        goodsRepository.insertScSkuActivity(skuCode, 1001001L);

        // 尽力同步 ES 搜索索引，失败不影响上架主流程
        try {
            SpuEntity indexed = SpuEntity.builder()
                    .spuId(spuId)
                    .merchantId(merchantId != null ? merchantId : 1L)
                    .shopId(shopId != null ? shopId : 2001L)
                    .categoryId(params.get("categoryId") == null ? null : Long.valueOf(String.valueOf(params.get("categoryId"))))
                    .brandName(params.get("brandName") == null ? null : String.valueOf(params.get("brandName")))
                    .goodsName(params.get("goodsName") == null ? null : String.valueOf(params.get("goodsName")))
                    .subTitle(params.get("subTitle") == null ? null : String.valueOf(params.get("subTitle")))
                    .mainImage(params.get("mainImage") == null ? null : String.valueOf(params.get("mainImage")))
                    .status("ON_SALE")
                    .recommendWeight(0)
                    .minGroupPrice(params.get("groupPrice") instanceof BigDecimal
                            ? (BigDecimal) params.get("groupPrice")
                            : params.get("groupPrice") == null ? null : new BigDecimal(String.valueOf(params.get("groupPrice"))))
                    .maxOriginalPrice(params.get("originalPrice") instanceof BigDecimal
                            ? (BigDecimal) params.get("originalPrice")
                            : params.get("originalPrice") == null ? null : new BigDecimal(String.valueOf(params.get("originalPrice"))))
                    .build();
            goodsSearchRepository.indexGoods(indexed);
        } catch (Exception e) {
            log.warn("sync goods search index failed after create spuId:{} msg:{}", spuId, e.getMessage());
        }

        return spuId;
    }

    @Override
    public List<SpuEntity> searchGoods(String keyword, int page, int size) {
        if (StringUtils.isBlank(keyword)) {
            return new ArrayList<>();
        }
        if (page < 1) page = 1;
        if (size < 1 || size > 50) size = 20;
        String normalized = GoodsSearchText.normalize(keyword);
        if (normalized.isEmpty()) {
            return new ArrayList<>();
        }
        List<SpuEntity> esResult = goodsSearchRepository.search(keyword.trim(), page, size);
        if (esResult != null && !esResult.isEmpty()) {
            return esResult;
        }

        // ES 不可用或无命中时，降级为 MySQL 上架列表关键字过滤（保证搜索可用）
        List<String> normalizedTerms = GoodsSearchQueryExpander.expand(keyword).stream()
                .map(GoodsSearchText::normalize)
                .filter(term -> !term.isEmpty())
                .toList();
        List<SpuEntity> fallback = new ArrayList<>();
        int scanPage = 1;
        while (fallback.size() < page * size) {
            List<SpuEntity> batch = goodsRepository.queryOnSaleList(scanPage, 50);
            if (batch == null || batch.isEmpty()) {
                break;
            }
            for (SpuEntity spu : batch) {
                String searchableText = GoodsSearchText.combine(
                        spu.getGoodsName(), spu.getSubTitle(), spu.getBrandName());
                if (normalizedTerms.stream().anyMatch(searchableText::contains)) {
                    fallback.add(spu);
                }
            }
            if (batch.size() < 50) {
                break;
            }
            scanPage++;
            if (scanPage > 20) {
                break;
            }
        }
        int from = Math.min((page - 1) * size, fallback.size());
        int to = Math.min(from + size, fallback.size());
        return fallback.subList(from, to);
    }

    @Override
    public int reindexOnSaleGoods() {
        int page = 1;
        int size = 50;
        int indexed = 0;
        Set<Long> indexedSpuIds = new HashSet<>();
        while (true) {
            List<SpuEntity> pageList = goodsRepository.queryOnSaleList(page, size);
            if (pageList == null || pageList.isEmpty()) {
                break;
            }
            for (SpuEntity spuEntity : pageList) {
                if (spuEntity.getSpuId() != null
                        && indexedSpuIds.add(spuEntity.getSpuId())
                        && goodsSearchRepository.indexGoods(spuEntity)) {
                    indexed++;
                }
            }
            if (pageList.size() < size) {
                break;
            }
            page++;
        }
        return indexed;
    }

    @Override
    public void updateSkuPrice(Long skuId, BigDecimal groupPrice, Integer stock) {
        goodsRepository.updateSkuPrice(skuId, groupPrice, stock);
    }

    @Override
    public void updateGoodsStatus(Long spuId, String status) {
        goodsRepository.updateGoodsStatus(spuId, status);
        try {
            if ("ON_SALE".equals(status)) {
                GoodsDetailEntity detail = goodsRepository.queryGoodsDetail(spuId);
                if (detail != null && detail.getSpu() != null) {
                    goodsSearchRepository.indexGoods(detail.getSpu());
                }
            } else {
                goodsSearchRepository.deleteGoods(spuId);
            }
        } catch (Exception e) {
            log.warn("sync goods search index failed after status update spuId:{} status:{} msg:{}",
                    spuId, status, e.getMessage());
        }
    }
}
