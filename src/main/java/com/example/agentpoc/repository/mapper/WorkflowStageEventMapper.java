package com.example.agentpoc.repository.mapper;

import com.example.agentpoc.repository.entity.WorkflowStageEventEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WorkflowStageEventMapper {

    int insertEvent(WorkflowStageEventEntity entity);

    List<WorkflowStageEventEntity> listByRequestId(@Param("requestId") String requestId);
}
