package br.edu.utfpr.edufeed.sheet.repository;

import br.edu.utfpr.edufeed.sheet.domain.UploadBatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UploadBatchRepository extends JpaRepository<UploadBatch, Long> {
}
