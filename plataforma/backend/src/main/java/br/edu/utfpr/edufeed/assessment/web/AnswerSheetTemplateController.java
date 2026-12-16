package br.edu.utfpr.edufeed.assessment.web;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnswerSheetTemplateController {

    private static final String TEMPLATE_PDF_RESOURCE = "fixtures/folha_respostas_layout_1.2.pdf";
    private static final String DOWNLOAD_FILENAME = "folha_respostas_layout_1.2.pdf";

    private final byte[] pdfBytes;

    public AnswerSheetTemplateController() throws IOException {
        ClassPathResource resource = new ClassPathResource(TEMPLATE_PDF_RESOURCE);
        try (InputStream in = resource.getInputStream()) {
            this.pdfBytes = in.readAllBytes();
        }
    }

    @GetMapping(value = "/api/answer-sheet-template.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadAnswerSheetTemplate() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentLength(pdfBytes.length);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(DOWNLOAD_FILENAME).build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
