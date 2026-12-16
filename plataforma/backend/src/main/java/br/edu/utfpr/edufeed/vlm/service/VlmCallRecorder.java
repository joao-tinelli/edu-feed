package br.edu.utfpr.edufeed.vlm.service;

import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persiste registros {@link VlmCall} em transação independente ({@code REQUIRES_NEW}) para
 * garantir que toda chamada ao VLM — inclusive falhas e JSON inválido — fique gravada (RF05).
 */
@Service
public class VlmCallRecorder {

    private final VlmCallRepository repository;

    public VlmCallRecorder(VlmCallRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public VlmCall saveNewTransaction(VlmCall call) {
        return repository.saveAndFlush(call);
    }
}
