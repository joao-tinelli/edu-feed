package br.edu.utfpr.edufeed.vlm.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import br.edu.utfpr.edufeed.vlm.web.VlmCallDto;
import br.edu.utfpr.edufeed.vlm.web.VlmCallPageDto;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminVlmCallService {

    private final VlmCallRepository repository;

    public AdminVlmCallService(VlmCallRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public VlmCallPageDto listCalls(
            Instant from,
            Instant to,
            VlmPurpose purpose,
            String model,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));

        Specification<VlmCall> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            if (purpose != null) {
                predicates.add(cb.equal(root.get("purpose"), purpose));
            }
            if (model != null && !model.isBlank()) {
                predicates.add(cb.equal(root.get("modelRequested"), model.trim()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<VlmCall> result = repository.findAll(
                spec,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));

        List<VlmCallDto> items = result.getContent().stream()
                .map(c -> new VlmCallDto(
                        c.getId(),
                        c.getCreatedAt(),
                        c.getPacificDay(),
                        c.getPurpose(),
                        c.getAnswerSheetId(),
                        c.getProvider(),
                        c.getModelRequested(),
                        c.getModelVersion(),
                        c.getPromptVersion(),
                        c.getPromptHash(),
                        c.getAttempt(),
                        c.getHttpStatus(),
                        c.getOutcome(),
                        c.getJsonValid(),
                        c.getLatencyMs(),
                        c.getTokensIn(),
                        c.getTokensOut(),
                        c.getTokensThinking(),
                        c.getCostUsd(),
                        c.getCostEquivalentUsd(),
                        c.getError()))
                .toList();

        return new VlmCallPageDto(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }
}
