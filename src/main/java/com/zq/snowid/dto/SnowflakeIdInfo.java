package com.zq.snowid.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class SnowflakeIdInfo {
    
    private Long snowflakeId;
    private Long timestamp;
    private Long workerId;
    private Long sequence;
    private Integer timestampBits;
    private Integer workerIdBits;
    private Integer sequenceBits;
    private Long epoch;
    
    public SnowflakeIdInfo() {
    }
    
    public SnowflakeIdInfo(Long snowflakeId, Long timestamp, Long workerId, Long sequence,
                            Integer timestampBits, Integer workerIdBits, Integer sequenceBits, Long epoch) {
        this.snowflakeId = snowflakeId;
        this.timestamp = timestamp;
        this.workerId = workerId;
        this.sequence = sequence;
        this.timestampBits = timestampBits;
        this.workerIdBits = workerIdBits;
        this.sequenceBits = sequenceBits;
        this.epoch = epoch;
    }
    
    public LocalDateTime getDateTime() {
        if (timestamp == null || epoch == null) {
            return null;
        }
        return LocalDateTime.ofInstant(
            Instant.ofEpochMilli(epoch + timestamp),
            ZoneId.systemDefault()
        );
    }
    
    public Long getSnowflakeId() {
        return snowflakeId;
    }
    
    public void setSnowflakeId(Long snowflakeId) {
        this.snowflakeId = snowflakeId;
    }
    
    public Long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }
    
    public Long getWorkerId() {
        return workerId;
    }
    
    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }
    
    public Long getSequence() {
        return sequence;
    }
    
    public void setSequence(Long sequence) {
        this.sequence = sequence;
    }
    
    public Integer getTimestampBits() {
        return timestampBits;
    }
    
    public void setTimestampBits(Integer timestampBits) {
        this.timestampBits = timestampBits;
    }
    
    public Integer getWorkerIdBits() {
        return workerIdBits;
    }
    
    public void setWorkerIdBits(Integer workerIdBits) {
        this.workerIdBits = workerIdBits;
    }
    
    public Integer getSequenceBits() {
        return sequenceBits;
    }
    
    public void setSequenceBits(Integer sequenceBits) {
        this.sequenceBits = sequenceBits;
    }
    
    public Long getEpoch() {
        return epoch;
    }
    
    public void setEpoch(Long epoch) {
        this.epoch = epoch;
    }
    
    public static SnowflakeIdInfoBuilder builder() {
        return new SnowflakeIdInfoBuilder();
    }
    
    public static class SnowflakeIdInfoBuilder {
        private Long snowflakeId;
        private Long timestamp;
        private Long workerId;
        private Long sequence;
        private Integer timestampBits;
        private Integer workerIdBits;
        private Integer sequenceBits;
        private Long epoch;
        
        public SnowflakeIdInfoBuilder snowflakeId(Long snowflakeId) {
            this.snowflakeId = snowflakeId;
            return this;
        }
        
        public SnowflakeIdInfoBuilder timestamp(Long timestamp) {
            this.timestamp = timestamp;
            return this;
        }
        
        public SnowflakeIdInfoBuilder workerId(Long workerId) {
            this.workerId = workerId;
            return this;
        }
        
        public SnowflakeIdInfoBuilder sequence(Long sequence) {
            this.sequence = sequence;
            return this;
        }
        
        public SnowflakeIdInfoBuilder timestampBits(Integer timestampBits) {
            this.timestampBits = timestampBits;
            return this;
        }
        
        public SnowflakeIdInfoBuilder workerIdBits(Integer workerIdBits) {
            this.workerIdBits = workerIdBits;
            return this;
        }
        
        public SnowflakeIdInfoBuilder sequenceBits(Integer sequenceBits) {
            this.sequenceBits = sequenceBits;
            return this;
        }
        
        public SnowflakeIdInfoBuilder epoch(Long epoch) {
            this.epoch = epoch;
            return this;
        }
        
        public SnowflakeIdInfo build() {
            return new SnowflakeIdInfo(snowflakeId, timestamp, workerId, sequence,
                timestampBits, workerIdBits, sequenceBits, epoch);
        }
    }
}
