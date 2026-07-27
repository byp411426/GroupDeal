package cn.byp.domain.trade.service.teamexpire.handler;

import cn.byp.domain.social.model.valobj.NotificationTypeEnumVO;
import cn.byp.domain.social.service.ISocialService;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.domain.trade.model.entity.TeamMemberOrderEntity;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 责任链 - 第五步：发送站内通知
 * <p>
 * 向团内所有成员发送拼团失败通知。
 */
@Slf4j
@Component
public class TeamNotifyHandler implements ILogicHandler<TeamExpireContext, TeamExpireContext, String> {

    @Resource
    private ISocialService socialService;

    @Override
    public String apply(TeamExpireContext context, TeamExpireContext dynamicContext) {
        List<TeamMemberOrderEntity> members = context.getMembers();
        if (null == members || members.isEmpty()) {
            log.info("拼团到期-无成员需要通知 teamId:{}", context.getTeamId());
            context.setNotified(true);
            return null;
        }

        String teamId = context.getTeamId();
        String title = "拼团失败";
        String content = "很抱歉，您参与的拼团（" + teamId + "）因未在规定时间内凑齐人数已失败，"
                + "已为您自动退款/取消订单。";

        int notifyCount = 0;
        for (TeamMemberOrderEntity member : members) {
            try {
                socialService.sendNotification(
                        member.getUserId(), title, content,
                        NotificationTypeEnumVO.TEAM_FAIL.getCode(), teamId);
                notifyCount++;
            } catch (Exception e) {
                log.error("拼团到期-发送通知失败 userId:{} teamId:{}", member.getUserId(), teamId, e);
            }
        }
        context.setNotified(true);
        log.info("拼团到期-通知发送完成 teamId:{} notifyCount:{}", teamId, notifyCount);

        // 责任链最后一步，返回结果
        return String.format("teamId=%s, members=%d, stockReversed=%s, couponsReleased=%s, ordersRefunded=%s, notified=%s",
                teamId, members.size(), context.isStockReversed(), context.isCouponsReleased(),
                context.isOrdersRefunded(), context.isNotified());
    }

}
