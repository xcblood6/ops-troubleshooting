package com.ops.troubleshooting.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ops.troubleshooting.dto.ApiResponse;
import com.ops.troubleshooting.dto.TemplateCreateRequest;
import com.ops.troubleshooting.dto.TemplateDTO;
import com.ops.troubleshooting.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping
    public ApiResponse<Page<TemplateDTO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.success(templateService.getTemplates(page, size, category, keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<TemplateDTO> getById(@PathVariable Long id) {
        TemplateDTO dto = templateService.getTemplateById(id);
        return dto != null ? ApiResponse.success(dto) : ApiResponse.error(404, "Template not found");
    }

    @PostMapping
    public ApiResponse<TemplateDTO> create(@RequestBody TemplateCreateRequest request) {
        return ApiResponse.success(templateService.createTemplate(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<TemplateDTO> update(@PathVariable Long id, @RequestBody TemplateCreateRequest request) {
        TemplateDTO dto = templateService.updateTemplate(id, request);
        return dto != null ? ApiResponse.success(dto) : ApiResponse.error(404, "Template not found");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        return templateService.deleteTemplate(id)
                ? ApiResponse.success()
                : ApiResponse.error(404, "Template not found");
    }

    @GetMapping("/check-name")
    public ApiResponse<Boolean> checkName(
            @RequestParam String name,
            @RequestParam(required = false) Long excludeId) {
        return ApiResponse.success(templateService.checkNameExists(name, excludeId));
    }

    @Delete("/batch")
    public ApiResponse<Void> batchDelete(@RequestBody List<Long> ids) {
        templateService.batchDeleteTemplates(ids);
        return ApiResponse.success();
    }
}
