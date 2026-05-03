package com.zq.snowid.entity;

import com.zq.snowid.enums.BizType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "generated_id_record")
public class GeneratedIdRecord {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "biz_type", nullable = false)
    private BizType bizType;
    
    @Column(name = "snowflake_id", nullable = false, unique = true)
    private Long snowflakeId;
    
    @Column(name = "timestamp", nullable = false)
    private Long timestamp;
    
    @Column(name = "worker_id", nullable = false)
    private Long workerId;
    
    @Column(name = "sequence", nullable = false)
    private Long sequence;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    public GeneratedIdRecord() {
    }
    
    public GeneratedIdRecord(Long id, BizType bizType, Long snowflakeId, Long timestamp,
                              Long workerId, Long sequence, LocalDateTime createdAt) {
        this.id = id;
        this.bizType = bizType;
        this.snowflakeId = snowflakeId;
        this.timestamp = timestamp;
        this.workerId = workerId;
        this.sequence = sequence;
        this.createdAt = createdAt;
    }
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public BizType getBizType() {
        return bizType;
    }
    
    public void setBizType(BizType bizType) {
        this.bizType = bizType;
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
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public static GeneratedIdRecordBuilder builder() {
        return new GeneratedIdRecordBuilder();
    }
    
    public static class GeneratedIdRecordBuilder {
        private Long id;
        private BizType bizType;
        private Long snowflakeId;
        private Long timestamp;
        private Long workerId;
        private Long sequence;
        private LocalDateTime createdAt;
        
        public GeneratedIdRecordBuilder id(Long id) {
            this.id = id;
            return this;
        }
        
        public GeneratedIdRecordBuilder bizType(BizType bizType) {
            this.bizType = bizType;
            return this;
        }
        
        public GeneratedIdRecordBuilder snowflakeId(Long snowflakeId) {
            this.snowflakeId = snowflakeId;
            return this;
        }
        
        public GeneratedIdRecordBuilder timestamp(Long timestamp) {
            this.timestamp = timestamp;
            return this;
        }
        
        public GeneratedIdRecordBuilder workerId(Long workerId) {
            this.workerId = workerId;
            return this;
        }
        
        public GeneratedIdRecordBuilder sequence(Long sequence) {
            this.sequence = sequence;
            return this;
        }
        
        public GeneratedIdRecordBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        
        public GeneratedIdRecord build() {
            return new GeneratedIdRecord(id, bizType, snowflakeId, timestamp,
                workerId, sequence, createdAt);
        }
    }
}
