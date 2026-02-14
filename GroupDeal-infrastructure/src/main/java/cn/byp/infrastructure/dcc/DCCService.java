package cn.byp.infrastructure.dcc;

import cn.byp.types.annotations.DCCValue;
import cn.byp.types.common.Constants;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class DCCService {

    //0关闭、1开启
    @DCCValue("downgradeSwitch:0")
    private String downgradeSwitch;

    @DCCValue("cutRange:100")
    private String cutRange;

    @DCCValue("scBlacklist:s02c02")
    private String scBlacklist;

    //判断是否降级
    public boolean isDowngradeSwitch() {
        return "1".equals(this.downgradeSwitch) ;
    }

    //判断是否在切量范围内
    public boolean isCutRange(String userId) {
        //计算用户的哈希码的绝对值
        int hashCode = Math.abs(userId.hashCode());
        //取最后两位看是否小于等于切量，小于等于就是在范围内
        int lastTwoNums = hashCode % 100;
        return lastTwoNums <= Integer.parseInt(cutRange);
    }

        /**
     * 判断黑名单拦截渠道，true 拦截、false 放行
     */
    public boolean isSCBlackIntercept(String source, String channel) {
        List<String> list = Arrays.asList(scBlacklist.split(Constants.SPLIT));
        return list.contains(source + channel);
    }


}
