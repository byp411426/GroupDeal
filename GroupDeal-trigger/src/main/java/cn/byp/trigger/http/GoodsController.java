package cn.byp.trigger.http;

import cn.byp.api.IGoodsService;
import cn.byp.api.dto.CategoryTreeResponseDTO;
import cn.byp.api.dto.GoodsDetailResponseDTO;
import cn.byp.api.dto.GoodsListResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.goods.model.entity.CategoryEntity;
import cn.byp.domain.goods.model.entity.GoodsDetailEntity;
import cn.byp.domain.goods.model.entity.SkuEntity;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.types.enums.ResponseCode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.po.User;
import java.math.BigDecimal;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品中心控制器（用户端）
 *
 * @author linnuo
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/goods")
public class GoodsController implements IGoodsService {

    @Resource
    private cn.byp.domain.goods.service.IGoodsService goodsDomainService;

    @Resource
    private IUserDao userDao;

    /**
     * 分页查询上架商品列表
     */
    @GetMapping("/list")
    @Override
    public Response<List<GoodsListResponseDTO>> listGoods(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        try {
            List<SpuEntity> spuList = goodsDomainService.listGoods(page, size);
            List<GoodsListResponseDTO> dtoList = spuList.stream()
                    .map(this::toListDTO)
                    .collect(Collectors.toList());
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dtoList)
                    .build();
        } catch (Exception e) {
            log.error("查询商品列表异常 page:{} size:{}", page, size, e);
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("查询商品列表异常")
                    .data(Collections.emptyList())
                    .build();
        }
    }

    /**
     * 按分类分页查询上架商品
     */
    @GetMapping("/list/category")
    @Override
    public Response<List<GoodsListResponseDTO>> listGoodsByCategory(
            @RequestParam(value = "categoryId") Long categoryId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        try {
            List<SpuEntity> spuList = goodsDomainService.listGoodsByCategory(categoryId, page, size);
            List<GoodsListResponseDTO> dtoList = spuList.stream()
                    .map(this::toListDTO)
                    .collect(Collectors.toList());
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dtoList)
                    .build();
        } catch (Exception e) {
            log.error("按分类查询商品列表异常 categoryId:{} page:{} size:{}", categoryId, page, size, e);
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("查询商品列表异常")
                    .data(Collections.emptyList())
                    .build();
        }
    }

    /**
     * 查询商品详情
     */
    @GetMapping("/detail")
    @Override
    public Response<GoodsDetailResponseDTO> getGoodsDetail(@RequestParam(value = "spuId") Long spuId) {
        try {
            GoodsDetailEntity detail = goodsDomainService.getGoodsDetail(spuId);
            if (detail == null || detail.getSpu() == null) {
                return Response.<GoodsDetailResponseDTO>builder()
                        .code(ResponseCode.E0001.getCode())
                        .info("商品不存在")
                        .data(null)
                        .build();
            }
            GoodsDetailResponseDTO dto = toDetailDTO(detail);
            return Response.<GoodsDetailResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dto)
                    .build();
        } catch (Exception e) {
            log.error("查询商品详情异常 spuId:{}", spuId, e);
            return Response.<GoodsDetailResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("查询商品详情异常")
                    .data(null)
                    .build();
        }
    }

    /**
     * 获取分类树
     */
    @GetMapping("/category_tree")
    @Override
    public Response<List<CategoryTreeResponseDTO>> getCategoryTree() {
        try {
            List<CategoryEntity> tree = goodsDomainService.getCategoryTree();
            List<CategoryTreeResponseDTO> dtoTree = tree.stream()
                    .map(this::toCategoryDTO)
                    .collect(Collectors.toList());
            return Response.<List<CategoryTreeResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dtoTree)
                    .build();
        } catch (Exception e) {
            log.error("查询分类树异常", e);
            return Response.<List<CategoryTreeResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("查询分类树异常")
                    .data(Collections.emptyList())
                    .build();
        }
    }

    /**
     * 关键词搜索上架商品（Elasticsearch）
     */
    @GetMapping("/search")
    public Response<List<GoodsListResponseDTO>> searchGoods(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        try {
            List<SpuEntity> spuList = goodsDomainService.searchGoods(keyword, page, size);
            List<GoodsListResponseDTO> dtoList = spuList.stream()
                    .map(this::toListDTO)
                    .collect(Collectors.toList());
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dtoList)
                    .build();
        } catch (Exception e) {
            log.error("搜索商品异常 keyword:{}", keyword, e);
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("搜索商品异常")
                    .data(Collections.emptyList())
                    .build();
        }
    }

    /**
     * 重建上架商品 ES 索引（运维补偿）
     */
    @PostMapping("/reindex")
    public Response<Integer> reindexGoods() {
        try {
            int indexed = goodsDomainService.reindexOnSaleGoods();
            return Response.<Integer>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("重建索引成功")
                    .data(indexed)
                    .build();
        } catch (Exception e) {
            log.error("重建商品索引异常", e);
            return Response.<Integer>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("重建商品索引异常")
                    .data(0)
                    .build();
        }
    }

    // ──────────────────────────────────────────────
    // Entity → DTO 转换
    // ──────────────────────────────────────────────

    private GoodsListResponseDTO toListDTO(SpuEntity entity) {
        return GoodsListResponseDTO.builder()
                .spuId(entity.getSpuId())
                .goodsName(entity.getGoodsName())
                .subTitle(entity.getSubTitle())
                .mainImage(entity.getMainImage())
                .brandName(entity.getBrandName())
                .categoryId(entity.getCategoryId())
                .groupPrice(entity.getMinGroupPrice())
                .originalPrice(entity.getMaxOriginalPrice())
                .salesCount(entity.getTotalSales())
                .recommendWeight(entity.getRecommendWeight())
                .build();
    }

    private GoodsDetailResponseDTO toDetailDTO(GoodsDetailEntity entity) {
        SpuEntity spu = entity.getSpu();
        List<GoodsDetailResponseDTO.SkuDTO> skuDTOs = entity.getSkuList() != null
                ? entity.getSkuList().stream().map(this::toSkuDTO).collect(Collectors.toList())
                : Collections.emptyList();

        GoodsDetailResponseDTO.SkuDTO defaultSkuDTO = entity.getDefaultSku() != null
                ? toSkuDTO(entity.getDefaultSku())
                : null;

        return GoodsDetailResponseDTO.builder()
                .spuId(spu.getSpuId())
                .goodsName(spu.getGoodsName())
                .subTitle(spu.getSubTitle())
                .mainImage(spu.getMainImage())
                .description(spu.getDescription())
                .brandName(spu.getBrandName())
                .categoryId(spu.getCategoryId())
                .categoryName(entity.getCategoryName())
                .shopName(entity.getShopName())
                .shopLogo(entity.getShopLogo())
                .merchantName(entity.getMerchantName())
                .images(entity.getImages() != null ? entity.getImages() : Collections.emptyList())
                .skuList(skuDTOs)
                .defaultSku(defaultSkuDTO)
                .build();
    }

    private GoodsDetailResponseDTO.SkuDTO toSkuDTO(SkuEntity entity) {
        return GoodsDetailResponseDTO.SkuDTO.builder()
                .skuId(entity.getSkuId())
                .skuCode(entity.getSkuCode())
                .skuName(entity.getSkuName())
                .originalPrice(entity.getOriginalPrice())
                .salePrice(entity.getSalePrice())
                .groupPrice(entity.getGroupPrice())
                .stock(entity.getStock())
                .salesCount(entity.getSalesCount())
                .isDefault(entity.getIsDefault())
                .build();
    }

    private CategoryTreeResponseDTO toCategoryDTO(CategoryEntity entity) {
        List<CategoryTreeResponseDTO> children = entity.getChildren() != null
                ? entity.getChildren().stream().map(this::toCategoryDTO).collect(Collectors.toList())
                : Collections.emptyList();

        return CategoryTreeResponseDTO.builder()
                .categoryId(entity.getCategoryId())
                .categoryName(entity.getCategoryName())
                .categoryLevel(entity.getCategoryLevel())
                .sortOrder(entity.getSortOrder())
                .icon(entity.getIcon())
                .children(children)
                .build();
    }

    // ==================== P2-2: 商家端商品管理 ====================

    /**
     * 商家商品列表：MERCHANT 只看自己绑定商家的商品（含下架），ADMIN 看全部商家商品
     */
    @GetMapping("/merchant/list")
    public Response<List<GoodsListResponseDTO>> merchantListGoods(
            @RequestParam(value = "userId") String userId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "50") int size) {
        try {
            User user = userDao.queryUserByUserId(userId);
            if (user == null || !("MERCHANT".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
                return Response.<List<GoodsListResponseDTO>>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("无权限：仅商家/小二可查看")
                        .data(Collections.emptyList())
                        .build();
            }
            // ADMIN 平台视角查全部；MERCHANT 只查自己绑定的商家
            String merchantUserId = "ADMIN".equals(user.getRole()) ? null : userId;
            List<SpuEntity> spuList = goodsDomainService.listMerchantGoods(merchantUserId, page, size);
            List<GoodsListResponseDTO> dtoList = spuList.stream()
                    .map(this::toMerchantListDTO)
                    .collect(Collectors.toList());
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info("查询成功")
                    .data(dtoList)
                    .build();
        } catch (Exception e) {
            log.error("商家商品列表查询异常 userId:{}", userId, e);
            return Response.<List<GoodsListResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("查询商品列表异常")
                    .data(Collections.emptyList())
                    .build();
        }
    }

    private GoodsListResponseDTO toMerchantListDTO(SpuEntity entity) {
        GoodsListResponseDTO dto = toListDTO(entity);
        dto.setStatus(entity.getStatus());
        dto.setDefaultSkuId(entity.getDefaultSkuId());
        return dto;
    }

    /**
     * 商家上传商品
     */
    @PostMapping("/merchant/create")
    public Response<Long> merchantCreateGoods(
            @RequestParam(value = "userId") String userId,
            @RequestBody MerchantGoodsCreateDTO requestDTO) {
        try {
            // 权限校验：仅MERCHANT/ADMIN可操作
            User user = userDao.queryUserByUserId(userId);
            if (user == null || !("MERCHANT".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
                return Response.<Long>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("无权限：仅商家可上传商品")
                        .build();
            }
            log.info("商家上传商品 userId:{} goodsName:{}", userId, requestDTO.getGoodsName());
            java.util.Map<String, Object> params = new java.util.HashMap<>();
            params.put("goodsName", requestDTO.getGoodsName());
            params.put("subTitle", requestDTO.getSubTitle());
            params.put("brandName", requestDTO.getBrandName());
            params.put("categoryId", requestDTO.getCategoryId());
            params.put("mainImage", requestDTO.getMainImage());
            params.put("description", requestDTO.getDescription());
            params.put("originalPrice", requestDTO.getOriginalPrice());
            params.put("groupPrice", requestDTO.getGroupPrice());
            params.put("stock", requestDTO.getStock());
            Long spuId = goodsDomainService.createGoods(params, userId);
            return Response.<Long>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(spuId)
                    .build();
        } catch (Exception e) {
            log.error("商家上传商品异常 userId:{}", userId, e);
            return Response.<Long>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 商家更新SKU价格/库存
     */
    @PutMapping("/merchant/update_sku")
    public Response<Boolean> merchantUpdateSku(
            @RequestParam(value = "userId") String userId,
            @RequestBody MerchantSkuUpdateDTO requestDTO) {
        try {
            User user = userDao.queryUserByUserId(userId);
            if (user == null || !("MERCHANT".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("无权限：仅商家可修改商品")
                        .build();
            }
            log.info("商家更新SKU userId:{} skuId:{} groupPrice:{} stock:{}", userId, requestDTO.getSkuId(), requestDTO.getGroupPrice(), requestDTO.getStock());
            goodsDomainService.updateSkuPrice(requestDTO.getSkuId(), requestDTO.getGroupPrice(), requestDTO.getStock());
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            log.error("商家更新SKU异常 userId:{} skuId:{}", userId, requestDTO.getSkuId(), e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 商家更新商品状态（上架/下架）
     */
    @PutMapping("/merchant/status")
    public Response<Boolean> merchantUpdateStatus(
            @RequestParam(value = "userId") String userId,
            @RequestParam(value = "spuId") Long spuId,
            @RequestParam(value = "status") String status) {
        try {
            User user = userDao.queryUserByUserId(userId);
            if (user == null || !("MERCHANT".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("无权限")
                        .build();
            }
            log.info("商家更新商品状态 userId:{} spuId:{} status:{}", userId, spuId, status);
            goodsDomainService.updateGoodsStatus(spuId, status);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            log.error("商家更新商品状态异常 userId:{} spuId:{}", userId, spuId, e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 商家上传商品图片（multipart），保存到本地 data/upload 目录，返回可访问URL
     */
    @PostMapping("/upload")
    public Response<String> uploadImage(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return Response.<String>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("文件为空")
                        .build();
            }
            if (file.getSize() > 5 * 1024 * 1024) {
                return Response.<String>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("图片不能超过5MB")
                        .build();
            }
            String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            String ext = originalName.contains(".") ? originalName.substring(originalName.lastIndexOf('.')).toLowerCase() : ".jpg";
            if (!ext.matches("\\.(jpg|jpeg|png|gif|webp)")) {
                return Response.<String>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("仅支持 jpg/png/gif/webp 图片")
                        .build();
            }
            java.io.File uploadDir = new java.io.File("data/upload");
            if (!uploadDir.exists() && !uploadDir.mkdirs()) {
                throw new java.io.IOException("创建上传目录失败");
            }
            String fileName = java.util.UUID.randomUUID().toString().replace("-", "") + ext;
            file.transferTo(new java.io.File(uploadDir, fileName).getAbsoluteFile());
            String url = "http://localhost:18093/upload/" + fileName;
            log.info("商品图片上传成功 fileName:{} size:{}", fileName, file.getSize());
            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(url)
                    .build();
        } catch (Exception e) {
            log.error("商品图片上传失败", e);
            return Response.<String>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("上传失败")
                    .build();
        }
    }

    // ── 商家端 DTO（内部类） ──
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class MerchantGoodsCreateDTO {
        private String goodsName;
        private String subTitle;
        private String brandName;
        private Long categoryId;
        private String mainImage;
        private String description;
        private BigDecimal originalPrice;
        private BigDecimal groupPrice;
        private Integer stock;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class MerchantSkuUpdateDTO {
        private Long skuId;
        private BigDecimal groupPrice;
        private Integer stock;
    }
}
