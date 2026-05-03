package com.zq.snowid.service;

import com.zq.snowid.core.SnowflakeGeneratorManager;
import com.zq.snowid.core.SnowflakeIdGenerator;
import com.zq.snowid.dto.SnowflakeIdInfo;
import com.zq.snowid.dto.WorkerStatus;
import com.zq.snowid.entity.GeneratedIdRecord;
import com.zq.snowid.entity.IdGeneratorConfig;
import com.zq.snowid.enums.BizType;
import com.zq.snowid.properties.SnowIdProperties;
import com.zq.snowid.repository.GeneratedIdRecordRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class IdGenerationService {
    
    private static final Logger log = LoggerFactory.getLogger(IdGenerationService.class);
    
    private final SnowflakeGeneratorManager generatorManager;
    private final GeneratedIdRecordRepository recordRepository;
    private final SnowIdProperties snowIdProperties;
    
    @Transactional
    public Long generateId(BizType bizType) {
        SnowflakeIdGenerator generator = generatorManager.getGenerator(bizType);
        long id = generator.nextId();
        
        saveIdRecord(bizType, id, generator);
        
        log.debug("Generated ID: {} for bizType: {}", id, bizType);
        return id;
    }
    
    @Transactional
    public List<Long> generateBatchIds(BizType bizType, int count) {
        if (count <= 0 || count > 1000) {
            throw new IllegalArgumentException("Count must be between 1 and 1000");
        }
        
        SnowflakeIdGenerator generator = generatorManager.getGenerator(bizType);
        List<Long> ids = generator.nextBatchIds(count);
        
        for (Long id : ids) {
            saveIdRecord(bizType, id, generator);
        }
        
        log.debug("Generated {} IDs for bizType: {}", ids.size(), bizType);
        return ids;
    }
    
    public SnowflakeIdInfo parseId(Long id, BizType bizType) {
        SnowflakeIdGenerator generator = generatorManager.getGenerator(bizType);
        return generator.parseId(id);
    }
    
    public SnowflakeIdInfo parseId(Long id) {
        Map<BizType, SnowflakeIdGenerator> generators = generatorManager.getGenerators();
        for (SnowflakeIdGenerator generator : generators.values()) {
            try {
                SnowflakeIdInfo info = generator.parseId(id);
                if (info.getTimestamp() > 0 && info.getTimestamp() <= System.currentTimeMillis()) {
                    return info;
                }
            } catch (Exception e) {
                continue;
            }
        }
        
        for (SnowflakeIdGenerator generator : generators.values()) {
            try {
                return generator.parseId(id);
            } catch (Exception e) {
                continue;
            }
        }
        
        throw new IllegalArgumentException("Cannot parse ID: " + id);
    }
    
    public List<WorkerStatus> getAllWorkerStatuses() {
        List<WorkerStatus> statuses = new ArrayList<>();
        Map<BizType, SnowflakeIdGenerator> generators = generatorManager.getGenerators();
        
        for (Map.Entry<BizType, SnowflakeIdGenerator> entry : generators.entrySet()) {
            BizType bizType = entry.getKey();
            SnowflakeIdGenerator generator = entry.getValue();
            IdGeneratorConfig config = generatorManager.getConfig(bizType);
            
            WorkerStatus status = WorkerStatus.builder()
                .bizType(bizType)
                .workerId(generator.getWorkerId())
                .lastTimestamp(generator.getLastTimestamp())
                .lastSequence(generator.getLastSequence())
                .lastGeneratedAt(convertToLocalDateTime(generator.getLastTimestamp()))
                .isActive(config.getStatus().name().equals("ACTIVE"))
                .idsGeneratedTotal(generator.getIdsGeneratedTotal())
                .build();
            
            statuses.add(status);
        }
        
        return statuses;
    }
    
    private void saveIdRecord(BizType bizType, Long id, SnowflakeIdGenerator generator) {
        SnowflakeIdInfo info = generator.parseId(id);
        
        GeneratedIdRecord record = GeneratedIdRecord.builder()
            .bizType(bizType)
            .snowflakeId(id)
            .timestamp(info.getTimestamp())
            .workerId(info.getWorkerId())
            .sequence(info.getSequence())
            .build();
        
        recordRepository.save(record);
    }
    
    private LocalDateTime convertToLocalDateTime(Long timestamp) {
        if (timestamp == null || timestamp <= 0) {
            return null;
        }
        return LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(timestamp),
            ZoneId.systemDefault()
        );
    }
}
