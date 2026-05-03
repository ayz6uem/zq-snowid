package com.zq.snowid.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ConfigUpdateRequest {
    
    @NotNull(message = "timestampBits is required")
    @Min(value = 39, message = "timestampBits must be at least 39")
    @Max(value = 43, message = "timestampBits cannot exceed 43")
    private Integer timestampBits;
    
    @NotNull(message = "workerIdBits is required")
    @Min(value = 5, message = "workerIdBits must be at least 5")
    @Max(value = 12, message = "workerIdBits cannot exceed 12")
    private Integer workerIdBits;
    
    @NotNull(message = "sequenceBits is required")
    @Min(value = 10, message = "sequenceBits must be at least 10")
    @Max(value = 15, message = "sequenceBits cannot exceed 15")
    private Integer sequenceBits;
    
    private Long workerId;
    
    public ConfigUpdateRequest() {
    }
    
    public ConfigUpdateRequest(Integer timestampBits, Integer workerIdBits, 
                                Integer sequenceBits, Long workerId) {
        this.timestampBits = timestampBits;
        this.workerIdBits = workerIdBits;
        this.sequenceBits = sequenceBits;
        this.workerId = workerId;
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
    
    public Long getWorkerId() {
        return workerId;
    }
    
    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }
    
    public static ConfigUpdateRequestBuilder builder() {
        return new ConfigUpdateRequestBuilder();
    }
    
    public static class ConfigUpdateRequestBuilder {
        private Integer timestampBits;
        private Integer workerIdBits;
        private Integer sequenceBits;
        private Long workerId;
        
        public ConfigUpdateRequestBuilder timestampBits(Integer timestampBits) {
            this.timestampBits = timestampBits;
            return this;
        }
        
        public ConfigUpdateRequestBuilder workerIdBits(Integer workerIdBits) {
            this.workerIdBits = workerIdBits;
            return this;
        }
        
        public ConfigUpdateRequestBuilder sequenceBits(Integer sequenceBits) {
            this.sequenceBits = sequenceBits;
            return this;
        }
        
        public ConfigUpdateRequestBuilder workerId(Long workerId) {
            this.workerId = workerId;
            return this;
        }
        
        public ConfigUpdateRequest build() {
            return new ConfigUpdateRequest(timestampBits, workerIdBits, sequenceBits, workerId);
        }
    }
}
