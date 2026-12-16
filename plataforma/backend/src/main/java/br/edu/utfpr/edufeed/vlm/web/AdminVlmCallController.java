package br.edu.utfpr.edufeed.vlm.web;

import java.time.Instant;

import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.service.AdminVlmCallService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/vlm-calls")
public class AdminVlmCallController {

    private final AdminVlmCallService service;

    public AdminVlmCallController(AdminVlmCallService service) {
        this.service = service;
    }

    @GetMapping
    public VlmCallPageDto listVlmCalls(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) VlmPurpose purpose,
            @RequestParam(required = false) String model,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.listCalls(from, to, purpose, model, page, size);
    }
}
