package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.domain.goods.model.entity.CategoryEntity;
import cn.byp.domain.goods.model.entity.GoodsDetailEntity;
import cn.byp.domain.goods.model.entity.SkuEntity;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.infrastructure.dao.ICategoryDao;
import cn.byp.infrastructure.dao.IGoodsImageDao;
import cn.byp.infrastructure.dao.IGoodsSkuDao;
import cn.byp.infrastructure.dao.IGoodsSpuDao;
import cn.byp.infrastructure.dao.IMerchantDao;
import cn.byp.infrastructure.dao.IMerchantUserDao;
import cn.byp.infrastructure.dao.IShopDao;
import cn.byp.infrastructure.dao.po.Category;
import cn.byp.infrastructure.dao.po.GoodsImage;
import cn.byp.infrastructure.dao.po.GoodsSku;
import cn.byp.infrastructure.dao.po.GoodsSpu;
import cn.byp.infrastructure.dao.po.Merchant;
import cn.byp.infrastructure.dao.po.MerchantUser;
import cn.byp.infrastructure.dao.po.Shop;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商品仓储实现
 *
 * @author linnuo
 */
@Repository
public class GoodsRepository implements IGoodsRepository {

    @Resource
    private IGoodsSpuDao goodsSpuDao;
    @Resource
    private IGoodsSkuDao goodsSkuDao;
    @Resource
    private IGoodsImageDao goodsImageDao;
    @Resource
    private ICategoryDao categoryDao;
    @Resource
    private IShopDao shopDao;
    @Resource
    private IMerchantDao merchantDao;
    @Resource
    private IMerchantUserDao merchantUserDao;

    @Override
    public List<SpuEntity> queryOnSaleList(int page, int size) {
        int offset = (page - 1) * size;
        List<GoodsSpu> spuList = goodsSpuDao.queryOnSaleList(offset, size);
        return spuList.stream().map(this::toSpuEntity).collect(Collectors.toList());
    }

    @Override
    public List<SpuEntity> queryOnSaleListByCategory(Long categoryId, int page, int size) {
        int offset = (page - 1) * size;
        List<GoodsSpu> spuList = goodsSpuDao.queryByCategoryId(categoryId, offset, size);
        return spuList.stream().map(this::toSpuEntity).collect(Collectors.toList());
    }

    @Override
    public Long queryMerchantIdByUserId(String userId) {
        List<MerchantUser> bindings = merchantUserDao.queryByUserId(userId);
        return bindings.isEmpty() ? null : bindings.get(0).getMerchantId();
    }

    @Override
    public Long queryShopIdByUserId(String userId) {
        List<MerchantUser> bindings = merchantUserDao.queryByUserId(userId);
        return bindings.isEmpty() ? null : bindings.get(0).getShopId();
    }

    @Override
    public SpuEntity querySpuBySkuCode(String skuCode) {
        if (skuCode == null || skuCode.isBlank()) {
            return null;
        }
        GoodsSku sku = goodsSkuDao.queryBySkuCode(skuCode);
        if (sku == null || sku.getSpuId() == null) {
            return null;
        }
        GoodsSpu spu = goodsSpuDao.queryBySpuId(sku.getSpuId());
        return spu == null ? null : toSpuEntity(spu);
    }

    @Override
    public List<SpuEntity> queryGoodsByMerchantId(Long merchantId, int page, int size) {
        int offset = (page - 1) * size;
        List<GoodsSpu> spuList = goodsSpuDao.queryByMerchantId(merchantId, offset, size);
        return spuList.stream().map(this::toSpuEntity).collect(Collectors.toList());
    }

    @Override
    public GoodsDetailEntity queryGoodsDetail(Long spuId) {
        // 1. 查询SPU
        GoodsSpu spu = goodsSpuDao.queryBySpuId(spuId);
        if (spu == null) {
            return null;
        }

        // 2. 查询SKU列表
        List<GoodsSku> skuList = goodsSkuDao.queryBySpuId(spuId);
        List<SkuEntity> skuEntities = skuList.stream().map(this::toSkuEntity).collect(Collectors.toList());

        // 3. 查询默认SKU
        SkuEntity defaultSku = null;
        GoodsSku defaultSkuPO = goodsSkuDao.queryDefaultSkuBySpuId(spuId);
        if (defaultSkuPO != null) {
            defaultSku = toSkuEntity(defaultSkuPO);
        } else if (!skuEntities.isEmpty()) {
            defaultSku = skuEntities.get(0);
        }

        // 4. 查询图片
        List<GoodsImage> images = goodsImageDao.queryBySpuId(spuId);
        List<String> imageUrls = images.stream()
                .map(GoodsImage::getImageUrl)
                .collect(Collectors.toList());

        // 5. 查询店铺
        String shopName = null;
        String shopLogo = null;
        Shop shop = shopDao.queryByShopId(spu.getShopId());
        if (shop != null) {
            shopName = shop.getShopName();
            shopLogo = shop.getLogo();
        }

        // 6. 查询商家
        String merchantName = null;
        Merchant merchant = merchantDao.queryByMerchantId(spu.getMerchantId());
        if (merchant != null) {
            merchantName = merchant.getMerchantName();
        }

        // 7. 查询分类名称
        String categoryName = null;
        Category category = categoryDao.queryByCategoryId(spu.getCategoryId());
        if (category != null) {
            categoryName = category.getCategoryName();
        }

        return GoodsDetailEntity.builder()
                .spu(toSpuEntity(spu))
                .skuList(skuEntities)
                .defaultSku(defaultSku)
                .images(imageUrls)
                .shopName(shopName)
                .shopLogo(shopLogo)
                .merchantName(merchantName)
                .categoryName(categoryName)
                .build();
    }

    @Override
    public List<SkuEntity> querySkuListBySpuId(Long spuId) {
        List<GoodsSku> skuList = goodsSkuDao.queryBySpuId(spuId);
        return skuList.stream().map(this::toSkuEntity).collect(Collectors.toList());
    }

    @Override
    public SkuEntity queryDefaultSkuBySpuId(Long spuId) {
        GoodsSku sku = goodsSkuDao.queryDefaultSkuBySpuId(spuId);
        return sku != null ? toSkuEntity(sku) : null;
    }

    @Override
    public int countOnSale() {
        return goodsSpuDao.countOnSale();
    }

    @Override
    public int countByCategoryId(Long categoryId) {
        return goodsSpuDao.countByCategoryId(categoryId);
    }

    @Override
    public List<CategoryEntity> queryAllCategories() {
        List<Category> categories = categoryDao.queryAllCategories();
        return categories.stream().map(this::toCategoryEntity).collect(Collectors.toList());
    }

    // ──────────────────────────────────────────────
    // PO → Entity 转换
    // ──────────────────────────────────────────────

    private SpuEntity toSpuEntity(GoodsSpu po) {
        return SpuEntity.builder()
                .spuId(po.getSpuId())
                .merchantId(po.getMerchantId())
                .shopId(po.getShopId())
                .categoryId(po.getCategoryId())
                .brandName(po.getBrandName())
                .goodsName(po.getGoodsName())
                .subTitle(po.getSubTitle())
                .mainImage(po.getMainImage())
                .description(po.getDescription())
                .sourceType(po.getSourceType())
                .status(po.getStatus())
                .recommendWeight(po.getRecommendWeight())
                .minGroupPrice(po.getMinGroupPrice())
                .maxOriginalPrice(po.getMaxOriginalPrice())
                .totalSales(po.getTotalSales())
                .defaultSkuId(po.getDefaultSkuId())
                .build();
    }

    private SkuEntity toSkuEntity(GoodsSku po) {
        return SkuEntity.builder()
                .skuId(po.getSkuId())
                .spuId(po.getSpuId())
                .skuCode(po.getSkuCode())
                .skuName(po.getSkuName())
                .specJson(po.getSpecJson())
                .originalPrice(po.getOriginalPrice())
                .salePrice(po.getSalePrice())
                .groupPrice(po.getGroupPrice())
                .stock(po.getStock())
                .lockedStock(po.getLockedStock())
                .salesCount(po.getSalesCount())
                .isDefault(po.getIsDefault() != null && po.getIsDefault() == 1)
                .status(po.getStatus())
                .build();
    }

    private CategoryEntity toCategoryEntity(Category po) {
        return CategoryEntity.builder()
                .categoryId(po.getCategoryId())
                .parentId(po.getParentId())
                .categoryName(po.getCategoryName())
                .categoryPath(po.getCategoryPath())
                .categoryLevel(po.getCategoryLevel())
                .sortOrder(po.getSortOrder())
                .icon(po.getIcon())
                .build();
    }

    // ==================== P2-2: 商家端写操作 ====================

    @Override
    public void insertGoodsSpu(Map<String, Object> spuData) {
        goodsSpuDao.insertGoodsSpu(spuData);
    }

    @Override
    public void insertGoodsSku(Map<String, Object> skuData) {
        goodsSkuDao.insertGoodsSku(skuData);
    }

    @Override
    public void insertGoodsImage(Long spuId, String imageUrl, int sortOrder) {
        goodsImageDao.insertGoodsImage(spuId, imageUrl, sortOrder);
    }

    @Override
    public void insertLegacySku(String goodsId, String goodsName) {
        // 直接用JDBC或现有DAO
        goodsSpuDao.insertLegacySku(goodsId, goodsName);
    }

    @Override
    public void insertScSkuActivity(String goodsId, Long activityId) {
        goodsSpuDao.insertScSkuActivity(goodsId, activityId);
    }

    @Override
    public void updateSkuPrice(Long skuId, BigDecimal groupPrice, Integer stock) {
        goodsSkuDao.updateSkuPrice(skuId, groupPrice, stock);
    }

    @Override
    public void updateGoodsStatus(Long spuId, String status) {
        goodsSpuDao.updateStatus(spuId, status);
    }
}
