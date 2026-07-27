package cn.byp.domain.trade.service;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.GroupBuyTeamEntity;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.domain.trade.model.entity.TeamMemberOrderEntity;
import cn.byp.domain.trade.service.teamexpire.handler.*;
import cn.byp.types.design.framework.link.model2.LinkArmory;
import cn.byp.types.design.framework.link.model2.chain.BusinessLinkedList;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 拼团到期处理服务实现
 * <p>
 * 使用 {@link BusinessLinkedList} 责任链模式编排退款流程：
 * <ol>
 *   <li>{@link TeamStatusUpdateHandler} - 更新团状态为失败</li>
 *   <li>{@link TeamStockReverseHandler} - 库存回补</li>
 *   <li>{@link TeamCouponReleaseHandler} - 释放优惠券</li>
 *   <li>{@link TeamOrderRefundHandler} - 标记订单退款</li>
 *   <li>{@link TeamNotifyHandler} - 发送站内通知</li>
 * </ol>
 */
@Slf4j
@Service
public class TeamExpireService implements ITeamExpireService {

    @Resource
    private ITradeRepository tradeRepository;

    @Resource
    private TeamStatusUpdateHandler teamStatusUpdateHandler;
    @Resource
    private TeamStockReverseHandler teamStockReverseHandler;
    @Resource
    private TeamCouponReleaseHandler teamCouponReleaseHandler;
    @Resource
    private TeamOrderRefundHandler teamOrderRefundHandler;
    @Resource
    private TeamNotifyHandler teamNotifyHandler;

    private BusinessLinkedList<TeamExpireContext, TeamExpireContext, String> teamExpireChain;

    @PostConstruct
    public void init() {
        LinkArmory<TeamExpireContext, TeamExpireContext, String> armory =
                new LinkArmory<>("teamExpireChain",
                        teamStatusUpdateHandler,
                        teamStockReverseHandler,
                        teamCouponReleaseHandler,
                        teamOrderRefundHandler,
                        teamNotifyHandler);
        this.teamExpireChain = armory.getLogicLink();
    }

    @Override
    public List<String> scanExpiredTeams(int limit) {
        List<GroupBuyTeamEntity> expiredTeams = tradeRepository.queryExpiredTeams(limit);
        if (null == expiredTeams || expiredTeams.isEmpty()) {
            return Collections.emptyList();
        }
        return expiredTeams.stream()
                .map(GroupBuyTeamEntity::getTeamId)
                .collect(Collectors.toList());
    }

    @Override
    public String processExpiredTeam(String teamId) {
        try {
            // 查询团信息
            GroupBuyTeamEntity team = tradeRepository.queryGroupBuyTeamByTeamId(teamId);
            if (null == team) {
                log.warn("拼团到期-团不存在 teamId:{}", teamId);
                return "team not found";
            }

            // 查询团内成员订单
            List<TeamMemberOrderEntity> members = tradeRepository.queryTeamMemberOrders(teamId);

            // 构建上下文
            TeamExpireContext context = TeamExpireContext.builder()
                    .teamId(teamId)
                    .activityId(team.getActivityId())
                    .targetCount(team.getTargetCount())
                    .completeCount(team.getCompleteCount())
                    .lockCount(team.getLockCount())
                    .validEndTime(team.getValidEndTime())
                    .members(members)
                    .build();

            // 执行责任链
            String result = teamExpireChain.apply(context, context);
            log.info("拼团到期-处理完成 teamId:{} result:{}", teamId, result);
            return result;
        } catch (Exception e) {
            log.error("拼团到期-处理失败 teamId:{}", teamId, e);
            return "error: " + e.getMessage();
        }
    }

}
