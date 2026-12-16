package br.edu.utfpr.edufeed.assessment.web;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import br.edu.utfpr.edufeed.IntegrationTestBase;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.domain.JustificationStatus;
import br.edu.utfpr.edufeed.assessment.service.AssessmentService;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.auth.service.LoginAttemptService;
import br.edu.utfpr.edufeed.common.web.ApiException;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import br.edu.utfpr.edufeed.vlm.domain.VlmOutcome;
import br.edu.utfpr.edufeed.vlm.domain.VlmPurpose;
import br.edu.utfpr.edufeed.vlm.repository.VlmCallRepository;
import br.edu.utfpr.edufeed.vlm.service.SimulatedVlmProvider;
import br.edu.utfpr.edufeed.vlm.service.VlmProviderException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AssessmentIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Autowired
    private AssessmentService assessmentService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private VlmCallRepository vlmCallRepository;

    @Autowired
    private SimulatedVlmProvider simulatedVlmProvider;

    @BeforeEach
    void setUp() {
        loginAttemptService.clearAll();
        simulatedVlmProvider.clearScriptedActions();
    }

    @AfterEach
    void tearDown() {
        simulatedVlmProvider.clearScriptedActions();
    }

    @Test
    void ca12_1_cannotCreateQuestion11OrOptionFValidatedInService() throws Exception {
        String email = "prof.ca12.1@utfpr.edu.br";
        String token = registerAndLoginTeacher(email);
        Long teacherId = userRepository.findByEmail(email).orElseThrow().getId();
        long classroomId = createClassroom(token, "AED CA-12.1", "2027/1");
        long assessmentId = createAssessment(token, classroomId, "Prova 1", "2027-04-10");

        // Tentativa com questão 11 diretamente no serviço e via HTTP PUT
        List<UpdateQuestionInput> withQuestion11 = buildCompleteQuestionInputs();
        List<UpdateQuestionInput> mutatedQ11 = new ArrayList<>(withQuestion11.subList(0, 9));
        mutatedQ11.add(new UpdateQuestionInput(11, "Questão 11 inválida", "A", buildFiveOptionInputs("Just")));
        UpdateAssessmentRequest q11Request = new UpdateAssessmentRequest("Prova 1", LocalDate.of(2027, 4, 10), mutatedQ11);

        assertThatThrownBy(() -> assessmentService.updateAssessment(teacherId, assessmentId, q11Request))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("INVALID_QUESTION_LAYOUT");

        mockMvc.perform(put("/api/assessments/" + assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(q11Request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_QUESTION_LAYOUT"));

        // Tentativa com alternativa F diretamente no serviço e via HTTP PUT
        List<UpdateOptionInput> optionsWithF = new ArrayList<>(buildFiveOptionInputs("Just").subList(0, 4));
        optionsWithF.add(new UpdateOptionInput("F", "Alternativa F inválida", "Justificativa F"));
        List<UpdateQuestionInput> mutatedOptF = new ArrayList<>(withQuestion11);
        mutatedOptF.set(0, new UpdateQuestionInput(1, "Enunciado 1", "A", optionsWithF));
        UpdateAssessmentRequest optFRequest = new UpdateAssessmentRequest("Prova 1", null, mutatedOptF);

        assertThatThrownBy(() -> assessmentService.updateAssessment(teacherId, assessmentId, optFRequest))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("INVALID_OPTION_LAYOUT");

        mockMvc.perform(put("/api/assessments/" + assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(optFRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_OPTION_LAYOUT"));

        // Tentativa de acionar rascunho na questão 11
        mockMvc.perform(post("/api/assessments/" + assessmentId + "/questions/11/draft-justifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_QUESTION_LAYOUT"));
    }

    @Test
    void ca12_2_markReadyFailsWithMissingListUntilAllFieldsFilledAndApprovedAndBlocksClassroomDelete() throws Exception {
        String token = registerAndLoginTeacher("prof.ca12.2@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-12.2", "2027/1");
        long assessmentId = createAssessment(token, classroomId, "Avaliação Completa", "2027-05-12");

        // Turma com avaliação não pode mais ser excluída (porta ClassroomAssessmentPort conectada)
        mockMvc.perform(delete("/api/classrooms/" + classroomId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASSROOM_HAS_ASSESSMENTS"));

        // Salva as 10 questões preenchidas à mão (ainda sem aprovação)
        UpdateAssessmentRequest fullManual = new UpdateAssessmentRequest(
                "Avaliação Completa",
                LocalDate.of(2027, 5, 12),
                buildCompleteQuestionInputs());

        mockMvc.perform(put("/api/assessments/" + assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fullManual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AssessmentStatus.DRAFT.name()))
                .andExpect(jsonPath("$.canMarkReady").value(false))
                .andExpect(jsonPath("$.missingItems.length()").value(10));

        // Tentar marcar como pronta falha com 409 e lista missingItems
        mockMvc.perform(post("/api/assessments/" + assessmentId + "/ready")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ASSESSMENT_NOT_READY"))
                .andExpect(jsonPath("$.missingItems.length()").value(10))
                .andExpect(jsonPath("$.missingItems[0]").value(
                        "Questão 1: justificativa pendente de aprovação nas alternativas A, B, C, D, E."));

        // Aprova as 10 questões
        for (int n = 1; n <= 10; n++) {
            mockMvc.perform(post("/api/assessments/" + assessmentId + "/questions/" + n + "/approve-justifications")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // Agora marcar como pronta funciona
        mockMvc.perform(post("/api/assessments/" + assessmentId + "/ready")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AssessmentStatus.READY.name()))
                .andExpect(jsonPath("$.canMarkReady").value(true))
                .andExpect(jsonPath("$.missingItems").isEmpty());

        // Sem folhas enviadas, pode voltar para DRAFT
        mockMvc.perform(post("/api/assessments/" + assessmentId + "/draft")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AssessmentStatus.DRAFT.name()));
    }

    @Test
    void ca12_3_and_ca12_4_llmDraftRecordsVlmCallSetsDraftLlmAndInvalidJsonPreservesExisting() throws Exception {
        String token = registerAndLoginTeacher("prof.ca12.3@utfpr.edu.br");
        long classroomId = createClassroom(token, "AED CA-12.3", "2027/1");
        long assessmentId = createAssessment(token, classroomId, "Prova LLM", null);

        // Preenche Q1 (sem justificativa) e Q2 (com justificativa escrita à mão)
        List<UpdateQuestionInput> questions = buildCompleteQuestionInputs();
        questions.set(0, new UpdateQuestionInput(1, "Qual estrutura usa LIFO?", "E", buildFiveOptionInputs("")));
        questions.set(1, new UpdateQuestionInput(2, "Qual a complexidade da busca binária?", "C",
                buildFiveOptionInputs("Justificativa autoral preservada")));

        mockMvc.perform(put("/api/assessments/" + assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateAssessmentRequest("Prova LLM", null, questions))))
                .andExpect(status().isOk());

        long callsBefore = vlmCallRepository.count();

        // CA-12.3: rascunho na Q1 preenche 5 justificativas como DRAFT_LLM, registra VlmCall e mantém status DRAFT
        MvcResult draftRes = mockMvc.perform(
                        post("/api/assessments/" + assessmentId + "/questions/1/draft-justifications")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AssessmentStatus.DRAFT.name()))
                .andExpect(jsonPath("$.questions[0].justificationsApproved").value(false))
                .andReturn();

        JsonNode draftJson = objectMapper.readTree(draftRes.getResponse().getContentAsString());
        JsonNode q1Options = draftJson.path("questions").get(0).path("options");
        assertThat(q1Options).hasSize(5);
        for (JsonNode opt : q1Options) {
            assertThat(opt.path("justificationStatus").asText()).isEqualTo(JustificationStatus.DRAFT_LLM.name());
            assertThat(opt.path("justification").asText()).isNotBlank();
            assertThat(opt.path("draftVlmCallId").isNumber()).isTrue();
        }
        assertThat(q1Options.get(4).path("justification").asText())
                .startsWith("A alternativa está correta porque");

        List<VlmCall> draftCalls = vlmCallRepository.findAllByPurposeOrderByCreatedAtDesc(VlmPurpose.JUSTIFICATION_DRAFT);
        assertThat(vlmCallRepository.count()).isEqualTo(callsBefore + 1);
        assertThat(draftCalls.getFirst().getOutcome()).isEqualTo(VlmOutcome.OK);
        assertThat(draftCalls.getFirst().getJsonValid()).isTrue();
        assertThat(draftCalls.getFirst().getPromptVersion()).isEqualTo("justificativas_v1");

        // CA-12.4: JSON inválido do LLM na Q2 mostra erro amigável, grava VlmCall(jsonValid=false) e NÃO apaga justificativas existentes
        simulatedVlmProvider.enqueueRawOutput("resposta fora do formato JSON esperado {{{");

        mockMvc.perform(post("/api/assessments/" + assessmentId + "/questions/2/draft-justifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("VLM_INVALID_JSON"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("mantidas")));

        assertThat(vlmCallRepository.count()).isEqualTo(callsBefore + 2);
        VlmCall invalidJsonCall = vlmCallRepository.findAllByPurposeOrderByCreatedAtDesc(VlmPurpose.JUSTIFICATION_DRAFT)
                .getFirst();
        assertThat(invalidJsonCall.getJsonValid()).isFalse();

        // Também testa erro 503 do provedor preservando as justificativas
        simulatedVlmProvider.enqueueFailure(new VlmProviderException(
                "simulated", 503, VlmOutcome.UNAVAILABLE, "Indisponível", null));
        mockMvc.perform(post("/api/assessments/" + assessmentId + "/questions/2/draft-justifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("VLM_UNAVAILABLE"));

        // Confirma que as 5 justificativas da Q2 continuam intactas no banco
        MvcResult getRes = mockMvc.perform(get("/api/assessments/" + assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode q2Options = objectMapper.readTree(getRes.getResponse().getContentAsString())
                .path("questions").get(1).path("options");
        for (JsonNode opt : q2Options) {
            assertThat(opt.path("justification").asText()).startsWith("Justificativa autoral preservada");
        }
    }

    @Test
    void ca12_6_downloadedAnswerSheetTemplateMatchesFixtureSha256() throws Exception {
        mockMvc.perform(get("/api/answer-sheet-template.pdf"))
                .andExpect(status().isUnauthorized());

        String token = registerAndLoginTeacher("prof.ca12.6@utfpr.edu.br");

        MvcResult pdfRes = mockMvc.perform(get("/api/answer-sheet-template.pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("folha_respostas_layout_1.2.pdf")))
                .andReturn();

        byte[] downloaded = pdfRes.getResponse().getContentAsByteArray();
        byte[] reference = Files.readAllBytes(Path.of("../specs/fixtures/folha_respostas_layout_1.2.pdf"));

        assertThat(sha256Hex(downloaded)).isEqualTo(sha256Hex(reference));
    }

    @Test
    void enforcesTeacherOwnershipAndRoleAuthorizationOnAssessmentEndpoints() throws Exception {
        String tokenA = registerAndLoginTeacher("prof.a.12@utfpr.edu.br");
        String tokenB = registerAndLoginTeacher("prof.b.12@utfpr.edu.br");
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");

        long classroomA = createClassroom(tokenA, "Turma A 12", "2027/1");
        long assessmentA = createAssessment(tokenA, classroomA, "Prova A", null);

        // Professor B recebe 404 em todas as rotas de avaliações de A
        mockMvc.perform(get("/api/classrooms/" + classroomA + "/assessments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/classrooms/" + classroomA + "/assessments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Invasão\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/assessments/" + assessmentA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ASSESSMENT_NOT_FOUND"));

        mockMvc.perform(post("/api/assessments/" + assessmentA + "/questions/1/draft-justifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/assessments/" + assessmentA + "/questions/1/approve-justifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/assessments/" + assessmentA + "/ready")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Admin recebe 403 nas rotas de avaliação (exclusivas de TEACHER)
        mockMvc.perform(get("/api/assessments/" + assessmentA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    private List<UpdateQuestionInput> buildCompleteQuestionInputs() {
        List<UpdateQuestionInput> list = new ArrayList<>();
        for (int n = 1; n <= 10; n++) {
            list.add(new UpdateQuestionInput(
                    n,
                    "Enunciado da questão " + n,
                    "B",
                    buildFiveOptionInputs("Justificativa da questão " + n)));
        }
        return list;
    }

    private List<UpdateOptionInput> buildFiveOptionInputs(String justificationPrefix) {
        return List.of("A", "B", "C", "D", "E").stream()
                .map(l -> new UpdateOptionInput(
                        l,
                        "Texto da alternativa " + l,
                        justificationPrefix.isEmpty() ? "" : justificationPrefix + " - alternativa " + l))
                .toList();
    }

    private long createClassroom(String teacherToken, String name, String term) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"term\":\"%s\"}".formatted(name, term)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createAssessment(String teacherToken, long classroomId, String title, String appliedOn) throws Exception {
        String appliedJson = appliedOn == null ? "null" : "\"" + appliedOn + "\"";
        MvcResult res = mockMvc.perform(post("/api/classrooms/" + classroomId + "/assessments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"%s\",\"appliedOn\":%s}".formatted(title, appliedJson)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private String registerAndLoginTeacher(String email) throws Exception {
        String adminToken = loginToken("admin@edufeed.test", "test-only-placeholder");
        MvcResult inviteRes = mockMvc.perform(post("/api/admin/invites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andReturn();
        String code = objectMapper.readTree(inviteRes.getResponse().getContentAsString()).get("code").asText();

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Docente %s",
                                  "email": "%s",
                                  "password": "Password123"
                                }
                                """.formatted(code, email, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private static String sha256Hex(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }
}
