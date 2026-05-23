package com.meituan.planner.mapper;

import com.meituan.planner.model.entity.Plan;
import com.meituan.planner.model.entity.PlanItem;
import com.meituan.planner.model.entity.PlanShare;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

// @Mapper — Feature 分支已下线（不再使用 MyBatis）
public interface PlanMapper {
    int insertPlan(Plan plan);
    Plan findById(@Param("id") Long id);
    Plan findByShareCode(@Param("shareCode") String shareCode);
    int updateStatus(@Param("id") Long id, @Param("status") String status);
    int updateShareCode(@Param("id") Long id, @Param("shareCode") String shareCode);
    List<Plan> findRecent();

    int insertPlanItem(PlanItem item);
    List<PlanItem> findItemsByPlanId(@Param("planId") Long planId);
    int updatePlanItemStatus(@Param("id") Long id, @Param("status") String status);
    int deletePlanItems(@Param("planId") Long planId);

    int insertShare(PlanShare share);
    PlanShare findShareByCode(@Param("shareCode") String shareCode);
    int updateShareStatus(@Param("id") Long id, @Param("status") String status, @Param("feedback") String feedback);
}