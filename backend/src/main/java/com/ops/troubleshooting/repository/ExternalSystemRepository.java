package com.ops.troubleshooting.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ops.troubleshooting.entity.ExternalSystem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExternalSystemRepository extends BaseMapper<ExternalSystem> {

    default List<ExternalSystem> findByStatus(Integer status) {
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExternalSystem>()
                .eq(ExternalSystem::getStatus, status));
    }
}
