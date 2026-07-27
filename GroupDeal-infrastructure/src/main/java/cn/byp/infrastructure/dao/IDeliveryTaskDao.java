package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.DeliveryTask;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface IDeliveryTaskDao {

    void insert(DeliveryTask deliveryTask);

    List<DeliveryTask> queryUnExecutedDeliveryTaskList();

    int updateDeliveryTaskStatusSuccess(DeliveryTask deliveryTask);

}
