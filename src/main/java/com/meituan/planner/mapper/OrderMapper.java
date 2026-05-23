package com.meituan.planner.mapper;

import com.meituan.planner.model.entity.PlanOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

// @Mapper — Feature 分支已下线（不再使用 MyBatis）
public interface OrderMapper {
    int insertOrder(PlanOrder order);
    PlanOrder findById(@Param("id") Long id);
    List<PlanOrder> findByPlanId(@Param("planId") Long planId);
    int updateOrderStatus(@Param("id") Long id, @Param("status") String status,
                          @Param("confirmCode") String confirmCode, @Param("errorMsg") String errorMsg);
}