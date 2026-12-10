package br.edu.utfpr.edufeed.common.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SampleController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void apiExceptionIsRenderedAsProblemDetailWithCodeAndPortugueseText() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ASSESSMENT_NOT_READY"))
                .andExpect(jsonPath("$.title").value("Avaliação incompleta"))
                .andExpect(jsonPath("$.detail").value("Aprove todas as justificativas antes de publicar."));
    }

    @Test
    void validationErrorIncludesFieldMapAndPortugueseSummary() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.errors.name").value("O nome é obrigatório."));
    }

    @Test
    void methodNotAllowedUsesPortugueseProblemDetail() throws Exception {
        mockMvc.perform(post("/test/conflict"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.title").value("Método não permitido"));
    }

    @Test
    void unexpectedExceptionDoesNotLeakInternalMessage() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.title").value("Erro interno"))
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado. Tente novamente mais tarde."));
    }

    @Test
    void securityExceptionsAreRethrownForSecurityFilterChain() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        assertThatThrownBy(() -> handler.rethrowSecurity(new AccessDeniedException("denied")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void fallbackForUnmappedStatusesProducesPortugueseDefaults() {
        ProblemDetail clientError = Problems.forStatus(HttpStatus.I_AM_A_TEAPOT);
        assertThat(clientError.getTitle()).isEqualTo("Requisição inválida");
        assertThat(clientError.getProperties()).containsEntry("code", "I_AM_A_TEAPOT");

        ProblemDetail serverError = Problems.forStatus(HttpStatus.BAD_GATEWAY);
        assertThat(serverError.getTitle()).isEqualTo("Erro interno");
        assertThat(serverError.getProperties()).containsEntry("code", "BAD_GATEWAY");
    }

    @RestController
    static class SampleController {

        record SampleInput(@NotBlank(message = "O nome é obrigatório.") String name) {
        }

        @GetMapping("/test/conflict")
        String conflict() {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ASSESSMENT_NOT_READY",
                    "Avaliação incompleta",
                    "Aprove todas as justificativas antes de publicar.");
        }

        @PostMapping("/test/validate")
        SampleInput validate(@Valid @RequestBody SampleInput input) {
            return input;
        }

        @GetMapping("/test/boom")
        String boom() {
            throw new IllegalStateException("segredo-interno-nao-deve-vazar");
        }
    }
}
