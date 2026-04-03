package com.example.agentpoc.repository.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.agentpoc.repository.entity.WorkflowExecutionEntity;

@Mapper
public interface WorkflowExecutionMapper {

    int insert(WorkflowExecutionEntity entity);

    WorkflowExecutionEntity findByRequestId(@Param("requestId") String requestId);

    WorkflowExecutionEntity findByRequestKey(@Param("requestKey") String requestKey);

    int updateStatusWithVersion(WorkflowExecutionEntity entity);

    int updateResultPayload(@Param("requestId") String requestId,
                            @Param("resultPayload") String resultPayload,
                            @Param("updatedAt") java.time.Instant updatedAt);

    List<WorkflowExecutionEntity> listByStatuses(@Param("statuses") List<String> statuses,
                                                 @Param("limit") int limit);

    List<WorkflowExecutionEntity> listRecent(@Param("limit") int limit);
}
