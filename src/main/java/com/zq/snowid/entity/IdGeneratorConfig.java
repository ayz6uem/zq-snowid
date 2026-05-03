package com.zq.snowid.entity;

import com.zq.snowid.enums.BizType;
import com.zq.snowid.enums.ConfigStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "id_generator_config", uniqueConstraints = {
    @UniqueConstraint(columnNames = "biz_type")
})
public class IdGeneratorConfig {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "biz_type", nullable = false)
    private BizType bizType;
    
    @Column(name = "worker_id", nullable = false)
    private Long workerId;
    
    @Column(name = "sequence_bits", nullable = false)
    private Integer sequenceBits;
    
    @Column(name = "timestamp_bits", nullable = false)
    private Integer timestampBits;
    
    @Column(name = "max_sequence", nullable = false)
    private Long maxSequence;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ConfigStatus status;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    public IdGeneratorConfig() {
    }
    
    public IdGeneratorConfig(Long id, BizType bizType, Long workerId, Integer sequenceBits,
                              Integer timestampBits, Long maxSequence, ConfigStatus status,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.bizType = bizType;
        this.workerId = workerId;
        this.sequenceBits = sequenceBits;
        this.timestampBits = timestampBits;
        this.maxSequence = maxSequence;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = ConfigStatus.ACTIVE;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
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
    
    public Long getWorkerId() {
        return workerId;
    }
    
    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }
    
    public Integer getSequenceBits() {
        return sequenceBits;
    }
    
    public void setSequenceBits(Integer sequenceBits) {
        this.sequenceBits = sequenceBits;
    }
    
    public Integer getTimestampBits() {
        return timestampBits;
    }
    
    public void setTimestampBits(Integer timestampBits) {
        this.timestampBits = timestampBits;
    }
    
    public Long getMaxSequence() {
        return maxSequence;
    }
    
    public void setMaxSequence(Long maxSequence) {
        this.maxSequence = maxSequence;
    }
    
    public ConfigStatus getStatus() {
        return status;
    }
    
    public void setStatus(ConfigStatus status) {
        this.status = status;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public static IdGeneratorConfigBuilder builder() {
        return new IdGeneratorConfigBuilder();
    }
    
    public static class IdGeneratorConfigBuilder {
        private Long id;
        private BizType bizType;
        private Long workerId;
        private Integer sequenceBits;
        private Integer timestampBits;
        private Long maxSequence;
        private ConfigStatus status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        
        public IdGeneratorConfigBuilder id(Long id) {
            this.id = id;
            return this;
        }
        
        public IdGeneratorConfigBuilder bizType(BizType bizType) {
            this.bizType = bizType;
            return this;
        }
        
        public IdGeneratorConfigBuilder workerId(Long workerId) {
            this.workerId = workerId;
            return this;
        }
        
        public IdGeneratorConfigBuilder sequenceBits(Integer sequenceBits) {
            this.sequenceBits = sequenceBits;
            return this;
        }
        
        public IdGeneratorConfigBuilder timestampBits(Integer timestampBits) {
            this.timestampBits = timestampBits;
            return this;
        }
        
        public IdGeneratorConfigBuilder maxSequence(Long maxSequence) {
            this.maxSequence = maxSequence;
            return this;
        }
        
        public IdGeneratorConfigBuilder status(ConfigStatus status) {
            this.status = status;
            return this;
        }
        
        public IdGeneratorConfigBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        
        public IdGeneratorConfigBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }
        
        public IdGeneratorConfig build() {
            return new IdGeneratorConfig(id, bizType, workerId, sequenceBits,
                timestampBits, maxSequence, status, createdAt, updatedAt);
        }
    }
}
