package cn.byp.types.design.framework.tree;

/**
 * @author linnuo
 * 策略映射器
 */
public interface StrategyMapper <T,D,R>{



//    返回来的就是一个执行器，相当于返回下一个要执行的东西
    StrategyHandler<T,D,R> get(T requestParameter,D dynamicContext);

}
