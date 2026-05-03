package com.zq.snowid.repository;

import com.zq.snowid.entity.IdGeneratorConfig;
import com.zq.snowid.enums.BizType;
import com.zq.snowid.enums.ConfigStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IdGeneratorConfigRepository extends JpaRepository<IdGeneratorConfig, Long> {
    
    Optional<IdGeneratorConfig> findByBizType(BizType bizType);
    
    List<IdGeneratorConfig> findByStatus(ConfigStatus status);
    
    boolean existsByBizType(BizType bizType);
}
