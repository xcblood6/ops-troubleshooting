package com.ops.troubleshooting.controller;

import com.ops.troubleshooting.dto.ApiResponse;
import com.ops.troubleshooting.dto.ExternalSystemDTO;
import com.ops.troubleshooting.service.ExternalSystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/external-systems")
@RequiredArgsConstructor
public class ExternalSystemController {

    private final ExternalSystemService externalSystemService;

    @GetMapping
    public ApiResponse<List<ExternalSystemDTO>> list() {
        return ApiResponse.success(externalSystemService.getAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<ExternalSystemDTO> getById(@PathVariable Long id) {
        ExternalSystemDTO dto = externalSystemService.getById(id);
        return dto != null ? ApiResponse.success(dto) : ApiResponse.error(404, "External system not found");
    }

    @PostMapping
    public ApiResponse<ExternalSystemDTO> create(@RequestBody ExternalSystemDTO dto) {
        return ApiResponse.success(externalSystemService.create(dto));
    }

    @PutMapping("/{id}")
    public ApiResponse<ExternalSystemDTO> update(@PathVariable Long id, @RequestBody ExternalSystemDTO dto) {
        ExternalSystemDTO updated = externalSystemService.update(id, dto);
        return updated != null ? ApiResponse.success(updated) : ApiResponse.error(404, "External system not found");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        return externalSystemService.delete(id)
                ? ApiResponse.success()
                : ApiResponse.error(404, "External system not found");
    }

    @PostMapping("/{id}/test")
    public ApiResponse<Boolean> testConnection(@PathVariable Long id) {
        return ApiResponse.success(externalSystemService.testConnection(id));
    }
}
