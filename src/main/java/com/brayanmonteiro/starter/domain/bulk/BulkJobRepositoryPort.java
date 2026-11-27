package com.brayanmonteiro.starter.domain.bulk;

import java.util.Optional;

public interface BulkJobRepositoryPort {
    BulkJob save(BulkJob job);

    Optional<BulkJob> findById(Long id);
}
