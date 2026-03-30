package com.ops.troubleshooting.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ops.troubleshooting.entity.NodeExecution;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface NodeExecutionRepository extends BaseMapper<NodeExecution> {

    default List<NodeExecution> findByExecutionId(Long executionId) {
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<NodeExecution>()
                .eq(NodeExecution::getExecutionId, executionId)
                .orderByAsc(NodeExecution::getCreateTime));
    }
}
