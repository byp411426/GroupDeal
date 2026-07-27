package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.DashboardBusinessMetric;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface IDashboardAnalyticsDao {

    DashboardBusinessMetric queryOverview(@Param("merchantId") Long merchantId,
                                          @Param("shopId") Long shopId,
                                          @Param("categoryId") Long categoryId,
                                          @Param("spuId") Long spuId,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    List<DashboardBusinessMetric> queryCategoryMetrics(@Param("merchantId") Long merchantId,
                                                       @Param("shopId") Long shopId,
                                                       @Param("categoryId") Long categoryId,
                                                       @Param("spuId") Long spuId,
                                                       @Param("startDate") String startDate,
                                                       @Param("endDate") String endDate);

    List<DashboardBusinessMetric> queryProductMetrics(@Param("merchantId") Long merchantId,
                                                      @Param("shopId") Long shopId,
                                                      @Param("categoryId") Long categoryId,
                                                      @Param("spuId") Long spuId,
                                                      @Param("startDate") String startDate,
                                                      @Param("endDate") String endDate,
                                                      @Param("limit") int limit);
}
