package br.edu.utfpr.edufeed.classroom.web;

import java.util.List;

public record CsvImportResultDto(
        int acceptedCount,
        int rejectedCount,
        List<StudentDto> imported,
        List<CsvRejectedLineDto> rejected
) {
}
