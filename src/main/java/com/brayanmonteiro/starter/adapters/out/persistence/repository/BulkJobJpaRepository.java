package com.brayanmonteiro.starter.adapters.out.persistence.repository;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.BulkJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BulkJobJpaRepository extends JpaRepository<BulkJobEntity, Long> {
}
