package com.zq.snowid.repository;

import com.zq.snowid.entity.GeneratedIdRecord;
import com.zq.snowid.enums.BizType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GeneratedIdRecordRepository extends JpaRepository<GeneratedIdRecord, Long> {
    
    List<GeneratedIdRecord> findByBizType(BizType bizType);
    
    boolean existsBySnowflakeId(Long snowflakeId);
}
