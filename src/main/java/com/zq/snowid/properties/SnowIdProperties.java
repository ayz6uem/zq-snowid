package com.zq.snowid.properties;

import com.zq.snowid.enums.ClockBackwardPolicy;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "snowid")
public class SnowIdProperties {
    
    private ClockBackwardPolicy clockBackwardPolicy = ClockBackwardPolicy.WAIT;
    
    private long maxWaitTimeMs = 1000;
    
    private long maxClockBackwardThresholdMs = 100;
    
    private int defaultTimestampBits = 41;
    
    private int defaultWorkerIdBits = 10;
    
    private int defaultSequenceBits = 12;
    
    private long epoch = 1577808000000L;
}
