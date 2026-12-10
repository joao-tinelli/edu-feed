package br.edu.utfpr.edufeed.auth.web;

public record StudentProfileDto(
        Long studentId,
        String studentName,
        String ra,
        Long classroomId,
        String classroomName,
        String classroomTerm
) {
}
