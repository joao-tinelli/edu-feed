package br.edu.utfpr.edufeed.vlm.repository;

import java.time.LocalDate;
import java.util.List;

import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VlmCallRepository extends JpaRepository<VlmCall, Long>, JpaSpecificationExecutor<VlmCall> {

    List<VlmCall> findAllByPurposeOrderByCreatedAtDesc(VlmPurpose purpose);

    long countByModelRequestedAndPacificDayAndHttpStatusIsNotNull(String modelRequested, LocalDate pacificDay);
}
