package com.zq.snowid.controller;

import com.zq.snowid.dto.ApiResponse;
import com.zq.snowid.dto.IdGenerationRequest;
import com.zq.snowid.dto.SnowflakeIdInfo;
import com.zq.snowid.dto.WorkerStatus;
import com.zq.snowid.service.IdGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "ID Generation", description = "分布式唯一ID生成API")
@RestController
@RequestMapping("/api/ids")
@RequiredArgsConstructor
public class IdController {
    
    private final IdGenerationService idGenerationService;
    
    @Operation(summary = "生成单个ID", description = "根据指定的业务类型生成唯一ID")
    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<Long>> generateId(@Valid @RequestBody IdGenerationRequest request) {
        Long id = idGenerationService.generateId(request.getBizType());
        return ResponseEntity.ok(ApiResponse.success("ID generated successfully", id));
    }
    
    @Operation(summary = "批量生成ID", description = "根据指定的业务类型批量生成唯一ID，数量上限1000")
    @PostMapping("/generate/batch")
    public ResponseEntity<ApiResponse<List<Long>>> generateBatchIds(@Valid @RequestBody IdGenerationRequest request) {
        if (request.getCount() == null) {
            request.setCount(10);
        }
        List<Long> ids = idGenerationService.generateBatchIds(request.getBizType(), request.getCount());
        return ResponseEntity.ok(ApiResponse.success("Batch IDs generated successfully", ids));
    }
    
    @Operation(summary = "解析ID", description = "解析Snowflake ID，还原出timestamp、workerId、sequence各段")
    @GetMapping("/parse/{id}")
    public ResponseEntity<ApiResponse<SnowflakeIdInfo>> parseId(@PathVariable Long id) {
        SnowflakeIdInfo info = idGenerationService.parseId(id);
        return ResponseEntity.ok(ApiResponse.success("ID parsed successfully", info));
    }
    
    @Operation(summary = "查询Worker运行状态", description = "查询当前各worker的运行状态")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<List<WorkerStatus>>> getStatus() {
        List<WorkerStatus> statuses = idGenerationService.getAllWorkerStatuses();
        return ResponseEntity.ok(ApiResponse.success(statuses));
    }
}
