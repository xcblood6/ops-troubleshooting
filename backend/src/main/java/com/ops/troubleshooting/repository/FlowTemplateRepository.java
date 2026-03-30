package com.ops.troubleshooting.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ops.troubleshooting.entity.FlowTemplate;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowTemplateRepository extends BaseMapper<FlowTemplate> {
}
