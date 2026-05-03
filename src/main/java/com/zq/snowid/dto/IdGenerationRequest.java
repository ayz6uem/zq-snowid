package com.zq.snowid.dto;

import com.zq.snowid.enums.BizType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class IdGenerationRequest {
    
    @NotNull(message = "bizType is required")
    private BizType bizType;
    
    @Min(value = 1, message = "count must be at least 1")
    @Max(value = 1000, message = "count cannot exceed 1000")
    private Integer count;
    
    public IdGenerationRequest() {
    }
    
    public IdGenerationRequest(BizType bizType, Integer count) {
        this.bizType = bizType;
        this.count = count;
    }
    
    public BizType getBizType() {
        return bizType;
    }
    
    public void setBizType(BizType bizType) {
        this.bizType = bizType;
    }
    
    public Integer getCount() {
        return count;
    }
    
    public void setCount(Integer count) {
        this.count = count;
    }
    
    public static IdGenerationRequestBuilder builder() {
        return new IdGenerationRequestBuilder();
    }
    
    public static class IdGenerationRequestBuilder {
        private BizType bizType;
        private Integer count;
        
        public IdGenerationRequestBuilder bizType(BizType bizType) {
            this.bizType = bizType;
            return this;
        }
        
        public IdGenerationRequestBuilder count(Integer count) {
            this.count = count;
            return this;
        }
        
        public IdGenerationRequest build() {
            return new IdGenerationRequest(bizType, count);
        }
    }
}
