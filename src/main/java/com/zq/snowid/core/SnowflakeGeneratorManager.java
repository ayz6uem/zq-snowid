package com.zq.snowid.core;

import com.zq.snowid.entity.IdGeneratorConfig;
import com.zq.snowid.enums.BizType;
import com.zq.snowid.enums.ClockBackwardPolicy;
import com.zq.snowid.enums.ConfigStatus;
import com.zq.snowid.exception.BizTypeNotFoundException;
import com.zq.snowid.exception.InvalidBitsException;
import com.zq.snowid.properties.SnowIdProperties;
import com.zq.snowid.repository.IdGeneratorConfigRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class SnowflakeGeneratorManager {
    
    private static final Logger log = LoggerFactory.getLogger(SnowflakeGeneratorManager.class);
    
    private final Map<BizType, SnowflakeIdGenerator> generators = new ConcurrentHashMap<>();
    
    private final Map<BizType, IdGeneratorConfig> configs = new ConcurrentHashMap<>();
    
    private final IdGeneratorConfigRepository configRepository;
    private final SnowIdProperties snowIdProperties;
    
    @PostConstruct
    public void init() {
        log.info("Initializing SnowflakeGeneratorManager...");
        for (BizType bizType : BizType.values()) {
            IdGeneratorConfig config = configRepository.findByBizType(bizType)
                .orElseGet(() -> createDefaultConfig(bizType));
            
            configs.put(bizType, config);
            if (config.getStatus() == ConfigStatus.ACTIVE) {
                createGenerator(bizType, config);
            }
        }
        log.info("SnowflakeGeneratorManager initialized with {} generators", generators.size());
    }
    
    private IdGeneratorConfig createDefaultConfig(BizType bizType) {
        int timestampBits = snowIdProperties.getDefaultTimestampBits();
        int workerIdBits = snowIdProperties.getDefaultWorkerIdBits();
        int sequenceBits = snowIdProperties.getDefaultSequenceBits();
        
        long maxSequence = ~(-1L << sequenceBits);
        long defaultWorkerId = getDefaultWorkerId(bizType);
        
        IdGeneratorConfig config = IdGeneratorConfig.builder()
            .bizType(bizType)
            .workerId(defaultWorkerId)
            .sequenceBits(sequenceBits)
            .timestampBits(timestampBits)
            .maxSequence(maxSequence)
            .status(ConfigStatus.ACTIVE)
            .build();
        
        return configRepository.save(config);
    }
    
    private long getDefaultWorkerId(BizType bizType) {
        return bizType.ordinal();
    }
    
    private void createGenerator(BizType bizType, IdGeneratorConfig config) {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(
            snowIdProperties.getEpoch(),
            config.getTimestampBits(),
            config.getWorkerIdBits(),
            config.getSequenceBits(),
            config.getWorkerId(),
            snowIdProperties.getClockBackwardPolicy(),
            snowIdProperties.getMaxWaitTimeMs(),
            snowIdProperties.getMaxClockBackwardThresholdMs()
        );
        generators.put(bizType, generator);
        log.info("Created generator for bizType: {} with workerId: {}", bizType, config.getWorkerId());
    }
    
    public SnowflakeIdGenerator getGenerator(BizType bizType) {
        SnowflakeIdGenerator generator = generators.get(bizType);
        if (generator == null) {
            throw new BizTypeNotFoundException("No active generator found for bizType: " + bizType);
        }
        return generator;
    }
    
    public IdGeneratorConfig getConfig(BizType bizType) {
        IdGeneratorConfig config = configs.get(bizType);
        if (config == null) {
            throw new BizTypeNotFoundException("No config found for bizType: " + bizType);
        }
        return config;
    }
    
    public void updateConfig(BizType bizType, int timestampBits, int workerIdBits, int sequenceBits, Long workerId) {
        validateBits(timestampBits, workerIdBits, sequenceBits);
        
        IdGeneratorConfig config = getConfig(bizType);
        
        config.setTimestampBits(timestampBits);
        config.setWorkerIdBits(workerIdBits);
        config.setSequenceBits(sequenceBits);
        config.setMaxSequence(~(-1L << sequenceBits));
        
        if (workerId != null) {
            long maxWorkerId = ~(-1L << workerIdBits);
            if (workerId < 0 || workerId > maxWorkerId) {
                throw new InvalidBitsException(
                    String.format("workerId must be between 0 and %d for %d bits", maxWorkerId, workerIdBits)
                );
            }
            config.setWorkerId(workerId);
        }
        
        config = configRepository.save(config);
        configs.put(bizType, config);
        
        if (config.getStatus() == ConfigStatus.ACTIVE) {
            createGenerator(bizType, config);
            log.info("Updated generator for bizType: {} with new config", bizType);
        }
    }
    
    private void validateBits(int timestampBits, int workerIdBits, int sequenceBits) {
        if (timestampBits + workerIdBits + sequenceBits != 63) {
            throw new InvalidBitsException(
                String.format("Total bits must be 63, but got %d",
                    timestampBits + workerIdBits + sequenceBits)
            );
        }
        
        if (timestampBits < 39 || timestampBits > 43) {
            throw new InvalidBitsException("timestampBits must be between 39 and 43");
        }
        
        if (workerIdBits < 5 || workerIdBits > 12) {
            throw new InvalidBitsException("workerIdBits must be between 5 and 12");
        }
        
        if (sequenceBits < 10 || sequenceBits > 15) {
            throw new InvalidBitsException("sequenceBits must be between 10 and 15");
        }
    }
    
    public Map<BizType, SnowflakeIdGenerator> getGenerators() {
        return generators;
    }
    
    public Map<BizType, IdGeneratorConfig> getConfigs() {
        return configs;
    }
}
