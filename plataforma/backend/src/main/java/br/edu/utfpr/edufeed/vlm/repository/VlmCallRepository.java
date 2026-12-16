package br.edu.utfpr.edufeed.vlm.repository;

import java.util.List;

import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VlmCallRepository extends JpaRepository<VlmCall, Long> {

    List<VlmCall> findAllByPurposeOrderByCreatedAtDesc(VlmPurpose purpose);
}
