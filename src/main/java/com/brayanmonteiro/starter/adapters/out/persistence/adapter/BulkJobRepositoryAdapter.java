package com.brayanmonteiro.starter.adapters.out.persistence.adapter;

import com.brayanmonteiro.starter.adapters.out.persistence.entity.BulkJobEntity;
import com.brayanmonteiro.starter.adapters.out.persistence.repository.BulkJobJpaRepository;
import com.brayanmonteiro.starter.domain.bulk.BulkJob;
import com.brayanmonteiro.starter.domain.bulk.BulkJobRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobStatus;
import com.brayanmonteiro.starter.domain.bulk.BulkJobType;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class BulkJobRepositoryAdapter implements BulkJobRepositoryPort {
    private final BulkJobJpaRepository repo;

    public BulkJobRepositoryAdapter(BulkJobJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public BulkJob save(BulkJob job) {
        return toDomain(repo.save(toEntity(job)));
    }

    @Override
    public Optional<BulkJob> findById(Long id) {
        return repo.findById(id).map(this::toDomain);
    }

    private BulkJobEntity toEntity(BulkJob job) {
        BulkJobEntity e = new BulkJobEntity();
        e.setId(job.getId());
        e.setType(job.getType().name());
        e.setStatus(job.getStatus().name());
        e.setTotal(job.getTotal());
        e.setProcessed(job.getProcessed());
        e.setFailed(job.getFailed());
        e.setRequestedBy(job.getRequestedBy());
        e.setPayloadJson(job.getPayloadJson());
        e.setErrorSummary(job.getErrorSummary());
        e.setCreatedAt(job.getCreatedAt());
        e.setUpdatedAt(job.getUpdatedAt());
        e.setFinishedAt(job.getFinishedAt());
        return e;
    }

    private BulkJob toDomain(BulkJobEntity e) {
        return new BulkJob(
                e.getId(),
                BulkJobType.valueOf(e.getType()),
                BulkJobStatus.valueOf(e.getStatus()),
                e.getTotal(),
                e.getProcessed(),
                e.getFailed(),
                e.getRequestedBy(),
                e.getPayloadJson(),
                e.getErrorSummary(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getFinishedAt()
        );
    }
}
