package com.zq.snowid.service;

import com.zq.snowid.core.SnowflakeGeneratorManager;
import com.zq.snowid.entity.IdGeneratorConfig;
import com.zq.snowid.enums.BizType;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ConfigService {
    
    private static final Logger log = LoggerFactory.getLogger(ConfigService.class);
    
    private final SnowflakeGeneratorManager generatorManager;
    
    public List<IdGeneratorConfig> getAllConfigs() {
        Map<BizType, IdGeneratorConfig> configMap = generatorManager.getConfigs();
        return new ArrayList<>(configMap.values());
    }
    
    public IdGeneratorConfig getConfig(BizType bizType) {
        return generatorManager.getConfig(bizType);
    }
    
    @Transactional
    public IdGeneratorConfig updateConfig(BizType bizType, int timestampBits, 
                                            int workerIdBits, int sequenceBits, Long workerId) {
        generatorManager.updateConfig(bizType, timestampBits, workerIdBits, sequenceBits, workerId);
        log.info("Updated config for bizType: {}", bizType);
        return generatorManager.getConfig(bizType);
    }
}
