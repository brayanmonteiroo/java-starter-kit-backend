package com.brayanmonteiro.starter.application.admin;

import com.brayanmonteiro.starter.domain.bulk.BulkJob;
import com.brayanmonteiro.starter.domain.bulk.BulkJobRepositoryPort;
import com.brayanmonteiro.starter.domain.bulk.BulkJobStatus;
import com.brayanmonteiro.starter.domain.bulk.BulkJobType;
import com.brayanmonteiro.starter.domain.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class BulkJobQueryUseCase {
    private final BulkJobRepositoryPort jobs;

    public BulkJobQueryUseCase(BulkJobRepositoryPort jobs) {
        this.jobs = jobs;
    }

    @Transactional(readOnly = true)
    public BulkJobView get(Long id) {
        BulkJob job = jobs.findById(id).orElseThrow(() -> new NotFoundException("Job não encontrado"));
        return new BulkJobView(
                job.getId(),
                job.getType(),
                job.getStatus(),
                job.getTotal(),
                job.getProcessed(),
                job.getFailed(),
                job.getErrorSummary(),
                job.getCreatedAt(),
                job.getUpdatedAt(),
                job.getFinishedAt()
        );
    }

    public record BulkJobView(
            Long id,
            BulkJobType type,
            BulkJobStatus status,
            int total,
            int processed,
            int failed,
            String errorSummary,
            Instant createdAt,
            Instant updatedAt,
            Instant finishedAt
    ) {}
}
