package br.edu.utfpr.edufeed.sheet.web;

public record UploadRejectedFileDto(
        String filename,
        String reason
) {
}
