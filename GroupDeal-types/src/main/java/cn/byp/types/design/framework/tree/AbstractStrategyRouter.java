package cn.byp.types.design.framework.tree;

import lombok.Getter;
import lombok.Setter;

/**
 * @author linnuo
 */
public abstract class AbstractStrategyRouter<T,D,R> implements StrategyHandler<T,D,R>,StrategyMapper<T,D,R> {

    @Getter
    @Setter
    protected StrategyHandler<T,D,R> defaultStrategyHandler = StrategyHandler.DEFAULT;

    public R router(T requestParameter,D dynamicContext)throws Exception{
        //获取路由的下一个执行器
        StrategyHandler<T, D, R> strategyHandler = get(requestParameter, dynamicContext);
        if(strategyHandler != null){
            //如果执行器不为空
            return strategyHandler.apply(requestParameter,dynamicContext);
        }

        return defaultStrategyHandler.apply(requestParameter,dynamicContext);
    }

}
