package cn.byp.types.design.framework.tree;

/**
 * @author linnuo
 * 策略执行器
 */
public interface StrategyHandler <T,D,R>{

    StrategyHandler DEFAULT =(T,D)->null;

    R apply(T requestParameter,D dynamicContext)throws Exception;

}
