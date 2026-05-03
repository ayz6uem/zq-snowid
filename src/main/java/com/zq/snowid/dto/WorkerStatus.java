package com.zq.snowid.dto;

import com.zq.snowid.enums.BizType;

import java.time.LocalDateTime;

public class WorkerStatus {
    
    private BizType bizType;
    private Long workerId;
    private Long lastTimestamp;
    private Long lastSequence;
    private LocalDateTime lastGeneratedAt;
    private boolean isActive;
    private Long idsGeneratedTotal;
    
    public WorkerStatus() {
    }
    
    public WorkerStatus(BizType bizType, Long workerId, Long lastTimestamp, Long lastSequence,
                        LocalDateTime lastGeneratedAt, boolean isActive, Long idsGeneratedTotal) {
        this.bizType = bizType;
        this.workerId = workerId;
        this.lastTimestamp = lastTimestamp;
        this.lastSequence = lastSequence;
        this.lastGeneratedAt = lastGeneratedAt;
        this.isActive = isActive;
        this.idsGeneratedTotal = idsGeneratedTotal;
    }
    
    public BizType getBizType() {
        return bizType;
    }
    
    public void setBizType(BizType bizType) {
        this.bizType = bizType;
    }
    
    public Long getWorkerId() {
        return workerId;
    }
    
    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }
    
    public Long getLastTimestamp() {
        return lastTimestamp;
    }
    
    public void setLastTimestamp(Long lastTimestamp) {
        this.lastTimestamp = lastTimestamp;
    }
    
    public Long getLastSequence() {
        return lastSequence;
    }
    
    public void setLastSequence(Long lastSequence) {
        this.lastSequence = lastSequence;
    }
    
    public LocalDateTime getLastGeneratedAt() {
        return lastGeneratedAt;
    }
    
    public void setLastGeneratedAt(LocalDateTime lastGeneratedAt) {
        this.lastGeneratedAt = lastGeneratedAt;
    }
    
    public boolean isActive() {
        return isActive;
    }
    
    public void setActive(boolean active) {
        isActive = active;
    }
    
    public Long getIdsGeneratedTotal() {
        return idsGeneratedTotal;
    }
    
    public void setIdsGeneratedTotal(Long idsGeneratedTotal) {
        this.idsGeneratedTotal = idsGeneratedTotal;
    }
    
    public static WorkerStatusBuilder builder() {
        return new WorkerStatusBuilder();
    }
    
    public static class WorkerStatusBuilder {
        private BizType bizType;
        private Long workerId;
        private Long lastTimestamp;
        private Long lastSequence;
        private LocalDateTime lastGeneratedAt;
        private boolean isActive;
        private Long idsGeneratedTotal;
        
        public WorkerStatusBuilder bizType(BizType bizType) {
            this.bizType = bizType;
            return this;
        }
        
        public WorkerStatusBuilder workerId(Long workerId) {
            this.workerId = workerId;
            return this;
        }
        
        public WorkerStatusBuilder lastTimestamp(Long lastTimestamp) {
            this.lastTimestamp = lastTimestamp;
            return this;
        }
        
        public WorkerStatusBuilder lastSequence(Long lastSequence) {
            this.lastSequence = lastSequence;
            return this;
        }
        
        public WorkerStatusBuilder lastGeneratedAt(LocalDateTime lastGeneratedAt) {
            this.lastGeneratedAt = lastGeneratedAt;
            return this;
        }
        
        public WorkerStatusBuilder isActive(boolean isActive) {
            this.isActive = isActive;
            return this;
        }
        
        public WorkerStatusBuilder idsGeneratedTotal(Long idsGeneratedTotal) {
            this.idsGeneratedTotal = idsGeneratedTotal;
            return this;
        }
        
        public WorkerStatus build() {
            return new WorkerStatus(bizType, workerId, lastTimestamp, lastSequence,
                lastGeneratedAt, isActive, idsGeneratedTotal);
        }
    }
}
