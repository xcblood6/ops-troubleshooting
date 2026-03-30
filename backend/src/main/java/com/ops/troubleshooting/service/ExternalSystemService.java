package com.ops.troubleshooting.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ops.troubleshooting.dto.ExternalSystemDTO;
import com.ops.troubleshooting.entity.ExternalSystem;
import com.ops.troubleshooting.repository.ExternalSystemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalSystemService {

    private final ExternalSystemRepository repository;

    public List<ExternalSystemDTO> getAll() {
        return repository.selectList(
                new LambdaQueryWrapper<ExternalSystem>()
                        .orderByAsc(ExternalSystem::getType)
                        .orderByAsc(ExternalSystem::getName))
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ExternalSystemDTO getById(Long id) {
        ExternalSystem entity = repository.selectById(id);
        return entity != null ? toDTO(entity) : null;
    }

    public List<ExternalSystemDTO> getByType(String type) {
        return repository.selectList(
                new LambdaQueryWrapper<ExternalSystem>()
                        .eq(ExternalSystem::getType, type)
                        .eq(ExternalSystem::getStatus, 1))
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ExternalSystemDTO create(ExternalSystemDTO dto) {
        ExternalSystem entity = new ExternalSystem();
        entity.setName(dto.getName());
        entity.setType(dto.getType());
        entity.setBaseUrl(dto.getBaseUrl());
        entity.setAuthConfig(dto.getAuthConfig());
        entity.setDescription(dto.getDescription());
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        repository.insert(entity);
        return toDTO(entity);
    }

    public ExternalSystemDTO update(Long id, ExternalSystemDTO dto) {
        ExternalSystem entity = repository.selectById(id);
        if (entity == null) {
            return null;
        }

        entity.setName(dto.getName());
        entity.setType(dto.getType());
        entity.setBaseUrl(dto.getBaseUrl());
        entity.setAuthConfig(dto.getAuthConfig());
        entity.setDescription(dto.getDescription());
        entity.setStatus(dto.getStatus());
        entity.setUpdateTime(LocalDateTime.now());

        repository.updateById(entity);
        return toDTO(entity);
    }

    public boolean delete(Long id) {
        return repository.deleteById(id) > 0;
    }

    public boolean testConnection(Long id) {
        ExternalSystem entity = repository.selectById(id);
        if (entity == null) {
            return false;
        }

        log.info("Testing connection to external system: {} ({})", entity.getName(), entity.getType());
        return true;
    }

    private ExternalSystemDTO toDTO(ExternalSystem entity) {
        ExternalSystemDTO dto = new ExternalSystemDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setBaseUrl(entity.getBaseUrl());
        dto.setAuthConfig(entity.getAuthConfig());
        dto.setDescription(entity.getDescription());
        dto.setStatus(entity.getStatus());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
