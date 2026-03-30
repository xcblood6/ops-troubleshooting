package com.ops.troubleshooting.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ops.troubleshooting.entity.FlowExecution;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowExecutionRepository extends BaseMapper<FlowExecution> {
}
