package br.edu.utfpr.edufeed.review.web;

import java.time.Duration;

import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import br.edu.utfpr.edufeed.review.service.SheetReviewService;
import br.edu.utfpr.edufeed.review.service.SheetReviewService.SheetImageResource;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SheetReviewController {

    private final SheetReviewService reviewService;

    public SheetReviewController(SheetReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/sheets/{id}")
    public AnswerSheetDetailDto getSheetDetail(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return reviewService.getSheetDetail(currentUser.id(), id);
    }

    @GetMapping("/api/sheets/{id}/image")
    public ResponseEntity<byte[]> getSheetImage(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        SheetImageResource image = reviewService.loadSheetImage(currentUser.id(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.mimeType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(image.bytes());
    }

    @PutMapping("/api/sheets/{id}/answers")
    public AnswerSheetDetailDto updateAnswers(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateSheetAnswersRequest request) {
        return reviewService.updateAnswers(currentUser.id(), id, request);
    }

    @PutMapping("/api/sheets/{id}/feedback/{n}")
    public AnswerSheetDetailDto updateQuestionFeedback(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @PathVariable int n,
            @Valid @RequestBody UpdateQuestionFeedbackRequest request) {
        return reviewService.updateQuestionFeedback(currentUser.id(), id, n, request);
    }

    @PostMapping("/api/sheets/{id}/feedback/regenerate")
    public AnswerSheetDetailDto regenerateFeedback(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean replaceTeacherEdits,
            @RequestBody(required = false) RegenerateFeedbackRequest body) {
        boolean effectiveReplace = replaceTeacherEdits
                || (body != null && Boolean.TRUE.equals(body.replaceTeacherEdits()));
        return reviewService.regenerateFeedback(currentUser.id(), id, effectiveReplace);
    }

    @PostMapping("/api/sheets/{id}/review")
    public AnswerSheetDetailDto markReviewed(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return reviewService.markReviewed(currentUser.id(), id);
    }

    @PostMapping("/api/assessments/{id}/publish")
    public PublishSheetsResultDto publishReviewedSheets(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @RequestBody(required = false) PublishSheetsRequest request) {
        return reviewService.publishReviewedSheets(currentUser.id(), id, request);
    }

    @PostMapping("/api/sheets/{id}/unpublish")
    public AnswerSheetDetailDto unpublishSheet(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return reviewService.unpublishSheet(currentUser.id(), id);
    }
}
