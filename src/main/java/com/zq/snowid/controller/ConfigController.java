package com.zq.snowid.controller;

import com.zq.snowid.dto.ApiResponse;
import com.zq.snowid.dto.ConfigUpdateRequest;
import com.zq.snowid.entity.IdGeneratorConfig;
import com.zq.snowid.enums.BizType;
import com.zq.snowid.service.ConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Configuration", description = "ID生成器配置管理API")
@RestController
@RequestMapping("/api/ids/config")
@RequiredArgsConstructor
public class ConfigController {
    
    private final ConfigService configService;
    
    @Operation(summary = "查询所有配置", description = "查询所有业务线的ID生成器配置")
    @GetMapping
    public ResponseEntity<ApiResponse<List<IdGeneratorConfig>>> getAllConfigs() {
        List<IdGeneratorConfig> configs = configService.getAllConfigs();
        return ResponseEntity.ok(ApiResponse.success(configs));
    }
    
    @Operation(summary = "更新配置", description = "更新指定业务线的位分配配置")
    @PutMapping("/{bizType}")
    public ResponseEntity<ApiResponse<IdGeneratorConfig>> updateConfig(
            @PathVariable BizType bizType,
            @Valid @RequestBody ConfigUpdateRequest request) {
        
        IdGeneratorConfig config = configService.updateConfig(
            bizType,
            request.getTimestampBits(),
            request.getWorkerIdBits(),
            request.getSequenceBits(),
            request.getWorkerId()
        );
        
        return ResponseEntity.ok(ApiResponse.success("Configuration updated successfully", config));
    }
}
