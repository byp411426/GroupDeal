package cn.byp.api;

import cn.byp.api.dto.CategoryTreeResponseDTO;
import cn.byp.api.dto.GoodsDetailResponseDTO;
import cn.byp.api.dto.GoodsListResponseDTO;
import cn.byp.api.response.Response;

import java.util.List;

/**
 * 商品中心服务接口
 *
 * @author linnuo
 */
public interface IGoodsService {

    /**
     * 分页查询上架商品列表
     *
     * @param page 页码（从1开始）
     * @param size 每页条数
     * @return 商品列表
     */
    Response<List<GoodsListResponseDTO>> listGoods(int page, int size);

    /**
     * 按分类分页查询上架商品
     *
     * @param categoryId 分类ID
     * @param page 页码
     * @param size 每页条数
     * @return 商品列表
     */
    Response<List<GoodsListResponseDTO>> listGoodsByCategory(Long categoryId, int page, int size);

    /**
     * 查询商品详情
     *
     * @param spuId 商品ID
     * @return 商品详情
     */
    Response<GoodsDetailResponseDTO> getGoodsDetail(Long spuId);

    /**
     * 获取分类树
     *
     * @return 分类树
     */
    Response<List<CategoryTreeResponseDTO>> getCategoryTree();
}
