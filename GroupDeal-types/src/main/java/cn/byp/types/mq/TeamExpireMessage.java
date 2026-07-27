package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 拼团到期消息
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TeamExpireMessage {

    private String messageId;
    private String teamId;
    private Long activityId;
    private Integer targetCount;
    private Integer completeCount;
    private Integer lockCount;
    private Date validEndTime;
    private Date sendTime;

}
