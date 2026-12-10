package br.edu.utfpr.edufeed.classroom.web;

public record CsvRejectedLineDto(
        int lineNumber,
        String rawLine,
        String reason
) {
}
