package com.ops.troubleshooting.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ops.troubleshooting.entity.FlowNode;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FlowNodeRepository extends BaseMapper<FlowNode> {

    default List<FlowNode> findByTemplateId(Long templateId) {
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FlowNode>()
                .eq(FlowNode::getTemplateId, templateId));
    }

    default void deleteByTemplateId(Long templateId) {
        delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FlowNode>()
                .eq(FlowNode::getTemplateId, templateId));
    }
}
