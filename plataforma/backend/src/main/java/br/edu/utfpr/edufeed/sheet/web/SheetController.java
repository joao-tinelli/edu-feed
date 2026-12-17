package br.edu.utfpr.edufeed.sheet.web;

import java.util.List;

import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheetStatus;
import br.edu.utfpr.edufeed.sheet.service.SheetUploadService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class SheetController {

    private final SheetUploadService uploadService;

    public SheetController(SheetUploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping(
            value = "/api/assessments/{id}/uploads",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadBatchResultDto uploadSheets(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return uploadService.uploadBatch(currentUser.id(), id, files);
    }

    @GetMapping("/api/assessments/{id}/sheets")
    public List<AnswerSheetSummaryDto> listSheets(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @RequestParam(required = false) AnswerSheetStatus status,
            @RequestParam(required = false) ReviewFlagType flagType) {
        return uploadService.listSheets(currentUser.id(), id, status, flagType);
    }

    @PostMapping("/api/sheets/{id}/reprocess")
    public AnswerSheetSummaryDto reprocessSheet(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        return uploadService.reprocessSheet(currentUser.id(), id);
    }
}
