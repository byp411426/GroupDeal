package cn.byp.test.domain.goods;

import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.domain.goods.adapter.repository.IGoodsSearchRepository;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.domain.goods.service.GoodsService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.when;

public class GoodsServiceSearchTest {

    @Mock
    private IGoodsRepository goodsRepository;

    @Mock
    private IGoodsSearchRepository goodsSearchRepository;

    @InjectMocks
    private GoodsService goodsService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void searchGoods_ignoresSpacesAndCommonSeparatorsWhenElasticsearchMisses() {
        SpuEntity iphone = SpuEntity.builder()
                .spuId(10121L)
                .goodsName("Apple iPhone 11 防震手机壳")
                .subTitle("适用于 6.1 英寸机型")
                .brandName("Apple")
                .build();

        when(goodsSearchRepository.search("iPhone11", 1, 20)).thenReturn(Collections.emptyList());
        when(goodsRepository.queryOnSaleList(1, 50)).thenReturn(List.of(iphone));

        List<SpuEntity> result = goodsService.searchGoods("iPhone11", 1, 20);

        assertEquals(List.of(iphone), result);
    }

    @Test
    public void searchGoods_expandsRelatedCommerceTermsWhenElasticsearchMisses() {
        SpuEntity iphone = SpuEntity.builder()
                .spuId(10121L)
                .goodsName("Apple iPhone 11 防震手机壳")
                .brandName("Apple")
                .build();

        when(goodsSearchRepository.search("苹果手机", 1, 20)).thenReturn(Collections.emptyList());
        when(goodsRepository.queryOnSaleList(1, 50)).thenReturn(List.of(iphone));

        List<SpuEntity> result = goodsService.searchGoods("苹果手机", 1, 20);

        assertEquals(List.of(iphone), result);
    }
}
