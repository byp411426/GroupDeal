package cn.byp.domain.trade.service;

import cn.byp.domain.trade.model.entity.TeamExpireContext;

import java.util.List;

/**
 * 拼团到期处理服务接口
 * <p>
 * 负责扫描到期未成团的拼团，并通过责任链执行退款流程。
 */
public interface ITeamExpireService {

    /**
     * 扫描到期团并返回待处理的 teamId 列表
     *
     * @param limit 最大扫描数量
     * @return 到期团 teamId 列表
     */
    List<String> scanExpiredTeams(int limit);

    /**
     * 处理单个到期团（通过责任链执行退款流程）
     *
     * @param teamId 拼团组队ID
     * @return 处理结果描述
     */
    String processExpiredTeam(String teamId);

}
