package br.edu.utfpr.edufeed.assessment.web;

import java.util.List;

import br.edu.utfpr.edufeed.assessment.service.AssessmentService;
import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @GetMapping("/api/classrooms/{classroomId}/assessments")
    public List<AssessmentSummaryDto> listByClassroom(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long classroomId) {
        return assessmentService.listByClassroom(currentUser.id(), classroomId);
    }

    @PostMapping("/api/classrooms/{classroomId}/assessments")
    public ResponseEntity<AssessmentDetailDto> createAssessment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long classroomId,
            @Valid @RequestBody CreateAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assessmentService.createAssessment(currentUser.id(), classroomId, request));
    }

    @GetMapping("/api/assessments/{id}")
    public AssessmentDetailDto getAssessment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return assessmentService.getAssessment(currentUser.id(), id);
    }

    @PutMapping("/api/assessments/{id}")
    public AssessmentDetailDto updateAssessment(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAssessmentRequest request) {
        return assessmentService.updateAssessment(currentUser.id(), id, request);
    }

    @PostMapping("/api/assessments/{id}/questions/{n}/draft-justifications")
    public AssessmentDetailDto draftJustifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @PathVariable int n) {
        return assessmentService.draftJustifications(currentUser.id(), id, n);
    }

    @PostMapping("/api/assessments/{id}/questions/{n}/approve-justifications")
    public AssessmentDetailDto approveJustifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @PathVariable int n) {
        return assessmentService.approveJustifications(currentUser.id(), id, n);
    }

    @PostMapping("/api/assessments/{id}/ready")
    public AssessmentDetailDto markReady(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return assessmentService.markReady(currentUser.id(), id);
    }

    @PostMapping("/api/assessments/{id}/draft")
    public AssessmentDetailDto reopenDraft(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return assessmentService.reopenDraft(currentUser.id(), id);
    }
}
