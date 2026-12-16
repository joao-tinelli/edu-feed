package br.edu.utfpr.edufeed.vlm.service;

import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;

public record VlmRequest(
        String model,
        String prompt,
        byte[] imageBytes,
        String imageMimeType,
        VlmPurpose purpose
) {
    public static VlmRequest textOnly(String model, String prompt, VlmPurpose purpose) {
        return new VlmRequest(model, prompt, null, null, purpose);
    }
}
