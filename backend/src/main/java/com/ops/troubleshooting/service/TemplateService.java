package com.ops.troubleshooting.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.troubleshooting.dto.TemplateCreateRequest;
import com.ops.troubleshooting.dto.TemplateDTO;
import com.ops.troubleshooting.entity.FlowNode;
import com.ops.troubleshooting.entity.FlowTemplate;
import com.ops.troubleshooting.repository.FlowNodeRepository;
import com.ops.troubleshooting.repository.FlowTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    private final FlowTemplateRepository templateRepository;
    private final FlowNodeRepository nodeRepository;
    private final ObjectMapper objectMapper;

    public Page<TemplateDTO> getTemplates(int page, int size, String category, String keyword) {
        Page<FlowTemplate> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<FlowTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FlowTemplate::getStatus, 1);

        if (category != null && !category.isEmpty()) {
            wrapper.eq(FlowTemplate::getCategory, category);
        }

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                    .like(FlowTemplate::getName, keyword)
                    .or()
                    .like(FlowTemplate::getProblemSymptom, keyword));
        }

        wrapper.orderByDesc(FlowTemplate::getUpdateTime);

        Page<FlowTemplate> result = templateRepository.selectPage(pageParam, wrapper);

        Page<TemplateDTO> dtoPage = new Page<>();
        dtoPage.setCurrent(result.getCurrent());
        dtoPage.setSize(result.getSize());
        dtoPage.setTotal(result.getTotal());
        dtoPage.setRecords(result.getRecords().stream()
                .map(this::toDTO)
                .collect(Collectors.toList()));

        return dtoPage;
    }

    public TemplateDTO getTemplateById(Long id) {
        FlowTemplate template = templateRepository.selectById(id);
        if (template == null) {
            return null;
        }

        TemplateDTO dto = toDTO(template);

        // Load nodes
        List<FlowNode> nodes = nodeRepository.findByTemplateId(id);
        dto.setNodes(nodes.stream()
                .map(this::toNodeDTO)
                .collect(Collectors.toList()));

        return dto;
    }

    @Transactional
    public TemplateDTO createTemplate(TemplateCreateRequest request) {
        FlowTemplate template = new FlowTemplate();
        template.setName(request.getName());
        template.setDescription(request.getDescription());
        template.setCategory(request.getCategory());
        template.setProblemSymptom(request.getProblemSymptom());
        template.setGraphData(request.getGraphData());
        template.setStatus(1);
        template.setCreateTime(LocalDateTime.now());
        template.setUpdateTime(LocalDateTime.now());

        templateRepository.insert(template);

        // Save nodes
        if (request.getNodes() != null) {
            for (TemplateCreateRequest.NodeRequest nodeRequest : request.getNodes()) {
                FlowNode node = new FlowNode();
                node.setTemplateId(template.getId());
                node.setNodeKey(nodeRequest.getNodeKey());
                node.setNodeType(nodeRequest.getNodeType());
                node.setName(nodeRequest.getName());
                node.setDescription(nodeRequest.getDescription());
                node.setDataSource(nodeRequest.getDataSource());
                node.setApiConfig(nodeRequest.getApiConfig());
                node.setConditionConfig(nodeRequest.getConditionConfig());
                node.setExperience(nodeRequest.getExperience());
                node.setPositionX(nodeRequest.getPositionX());
                node.setPositionY(nodeRequest.getPositionY());
                node.setCreateTime(LocalDateTime.now());
                node.setUpdateTime(LocalDateTime.now());
                nodeRepository.insert(node);
            }
        }

        return getTemplateById(template.getId());
    }

    @Transactional
    public TemplateDTO updateTemplate(Long id, TemplateCreateRequest request) {
        FlowTemplate template = templateRepository.selectById(id);
        if (template == null) {
            return null;
        }

        template.setName(request.getName());
        template.setDescription(request.getDescription());
        template.setCategory(request.getCategory());
        template.setProblemSymptom(request.getProblemSymptom());
        template.setGraphData(request.getGraphData());
        template.setUpdateTime(LocalDateTime.now());

        templateRepository.updateById(template);

        // Delete old nodes and insert new ones
        nodeRepository.deleteByTemplateId(id);

        if (request.getNodes() != null) {
            for (TemplateCreateRequest.NodeRequest nodeRequest : request.getNodes()) {
                FlowNode node = new FlowNode();
                node.setTemplateId(id);
                node.setNodeKey(nodeRequest.getNodeKey());
                node.setNodeType(nodeRequest.getNodeType());
                node.setName(nodeRequest.getName());
                node.setDescription(nodeRequest.getDescription());
                node.setDataSource(nodeRequest.getDataSource());
                node.setApiConfig(nodeRequest.getApiConfig());
                node.setConditionConfig(nodeRequest.getConditionConfig());
                node.setExperience(nodeRequest.getExperience());
                node.setPositionX(nodeRequest.getPositionX());
                node.setPositionY(nodeRequest.getPositionY());
                node.setCreateTime(LocalDateTime.now());
                node.setUpdateTime(LocalDateTime.now());
                nodeRepository.insert(node);
            }
        }

        return getTemplateById(id);
    }

    @Transactional
    public boolean deleteTemplate(Long id) {
        nodeRepository.deleteByTemplateId(id);
        return templateRepository.deleteById(id) > 0;
    }

    public List<TemplateDTO> searchBySymptom(String keyword) {
        LambdaQueryWrapper<FlowTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FlowTemplate::getStatus, 1);
        wrapper.and(w -> w
                .like(FlowTemplate::getName, keyword)
                .or()
                .like(FlowTemplate::getProblemSymptom, keyword)
                .or()
                .like(FlowTemplate::getDescription, keyword));

        return templateRepository.selectList(wrapper).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public Map<String, Object> exportTemplate(Long id) {
        TemplateDTO dto = getTemplateById(id);
        if (dto == null) {
            return null;
        }

        Map<String, Object> exportData = new HashMap<>();
        exportData.put("version", "1.0");
        exportData.put("exportTime", LocalDateTime.now().toString());

        Map<String, Object> templateData = new HashMap<>();
        templateData.put("name", dto.getName());
        templateData.put("description", dto.getDescription());
        templateData.put("category", dto.getCategory());
        templateData.put("problemSymptom", dto.getProblemSymptom());
        exportData.put("template", templateData);

        exportData.put("nodes", dto.getNodes());
        exportData.put("graphData", dto.getGraphData());

        return exportData;
    }

    @Transactional
    public TemplateDTO importTemplate(Map<String, Object> importData, String newName) {
        @SuppressWarnings("unchecked")
        Map<String, Object> templateData = (Map<String, Object>) importData.get("template");

        TemplateCreateRequest request = new TemplateCreateRequest();
        request.setName(newName != null ? newName : (String) templateData.get("name"));
        request.setDescription((String) templateData.get("description"));
        request.setCategory((String) templateData.get("category"));
        request.setProblemSymptom((String) templateData.get("problemSymptom"));
        request.setGraphData(importData.get("graphData"));

        // Convert nodes
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> nodesData = (List<Map<String, Object>>) importData.get("nodes");
        if (nodesData != null) {
            List<TemplateCreateRequest.NodeRequest> nodes = nodesData.stream().map(nodeData -> {
                TemplateCreateRequest.NodeRequest node = new TemplateCreateRequest.NodeRequest();
                node.setNodeKey((String) nodeData.get("nodeKey"));
                node.setNodeType((String) nodeData.get("nodeType"));
                node.setName((String) nodeData.get("name"));
                node.setDescription((String) nodeData.get("description"));
                node.setDataSource((String) nodeData.get("dataSource"));
                node.setApiConfig(nodeData.get("apiConfig"));
                node.setConditionConfig(nodeData.get("conditionConfig"));
                node.setExperience((String) nodeData.get("experience"));

                if (nodeData.get("positionX") != null) {
                    node.setPositionX(((Number) nodeData.get("positionX")).intValue());
                }
                if (nodeData.get("positionY") != null) {
                    node.setPositionY(((Number) nodeData.get("positionY")).intValue());
                }
                return node;
            }).collect(Collectors.toList());
            request.setNodes(nodes);
        }

        return createTemplate(request);
    }

    @Transactional
    public TemplateDTO duplicateTemplate(Long id, String newName) {
        TemplateDTO original = getTemplateById(id);
        if (original == null) {
            return null;
        }

        TemplateCreateRequest request = new TemplateCreateRequest();
        request.setName(newName != null ? newName : original.getName() + " (副本)");
        request.setDescription(original.getDescription());
        request.setCategory(original.getCategory());
        request.setProblemSymptom(original.getProblemSymptom());
        request.setGraphData(original.getGraphData());

        if (original.getNodes() != null) {
            List<TemplateCreateRequest.NodeRequest> nodes = original.getNodes().stream().map(nodeDTO -> {
                TemplateCreateRequest.NodeRequest node = new TemplateCreateRequest.NodeRequest();
                node.setNodeKey(nodeDTO.getNodeKey());
                node.setNodeType(nodeDTO.getNodeType());
                node.setName(nodeDTO.getName());
                node.setDescription(nodeDTO.getDescription());
                node.setDataSource(nodeDTO.getDataSource());
                node.setApiConfig(nodeDTO.getApiConfig());
                node.setConditionConfig(nodeDTO.getConditionConfig());
                node.setExperience(nodeDTO.getExperience());
                node.setPositionX(nodeDTO.getPositionX());
                node.setPositionY(nodeDTO.getPositionY());
                return node;
            }).collect(Collectors.toList());
            request.setNodes(nodes);
        }

        return createTemplate(request);
    }

    public List<String> getCategories() {
        List<FlowTemplate> templates = templateRepository.selectList(
                new LambdaQueryWrapper<FlowTemplate>()
                        .eq(FlowTemplate::getStatus, 1)
                        .select(FlowTemplate::getCategory)
                        .isNotNull(FlowTemplate::getCategory)
                        .groupBy(FlowTemplate::getCategory));

        return templates.stream()
                .map(FlowTemplate::getCategory)
                .filter(c -> c != null && !c.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    private TemplateDTO toDTO(FlowTemplate template) {
        TemplateDTO dto = new TemplateDTO();
        dto.setId(template.getId());
        dto.setName(template.getName());
        dto.setDescription(template.getDescription());
        dto.setCategory(template.getCategory());
        dto.setProblemSymptom(template.getProblemSymptom());
        dto.setGraphData(template.getGraphData());
        dto.setStatus(template.getStatus());
        dto.setCreateTime(template.getCreateTime());
        dto.setUpdateTime(template.getUpdateTime());
        return dto;
    }

    private TemplateDTO.NodeDTO toNodeDTO(FlowNode node) {
        TemplateDTO.NodeDTO dto = new TemplateDTO.NodeDTO();
        dto.setId(node.getId());
        dto.setNodeKey(node.getNodeKey());
        dto.setNodeType(node.getNodeType());
        dto.setName(node.getName());
        dto.setDescription(node.getDescription());
        dto.setDataSource(node.getDataSource());
        dto.setApiConfig(node.getApiConfig());
        dto.setConditionConfig(node.getConditionConfig());
        dto.setExperience(node.getExperience());
        dto.setPositionX(node.getPositionX());
        dto.setPositionY(node.getPositionY());
        return dto;
    }
}
