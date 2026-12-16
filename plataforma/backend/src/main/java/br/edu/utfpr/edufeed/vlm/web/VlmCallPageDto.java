package br.edu.utfpr.edufeed.vlm.web;

import java.util.List;

public record VlmCallPageDto(
        List<VlmCallDto> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
