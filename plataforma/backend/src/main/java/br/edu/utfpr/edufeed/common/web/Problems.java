package br.edu.utfpr.edufeed.common.web;

import java.net.URI;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/**
 * Fábrica de {@link ProblemDetail} com títulos e mensagens em português e um {@code code} estável.
 */
public final class Problems {

    public static final String PROPERTY_CODE = "code";

    private static final Map<Integer, String[]> DEFAULTS = Map.ofEntries(
            Map.entry(400, new String[] {"BAD_REQUEST", "Requisição inválida",
                    "A requisição contém dados inválidos."}),
            Map.entry(401, new String[] {"UNAUTHORIZED", "Não autenticado",
                    "É preciso entrar no sistema para acessar este recurso."}),
            Map.entry(403, new String[] {"FORBIDDEN", "Acesso negado",
                    "Você não tem permissão para acessar este recurso."}),
            Map.entry(404, new String[] {"NOT_FOUND", "Recurso não encontrado",
                    "O recurso solicitado não foi encontrado."}),
            Map.entry(405, new String[] {"METHOD_NOT_ALLOWED", "Método não permitido",
                    "O método HTTP usado não é aceito neste endereço."}),
            Map.entry(406, new String[] {"NOT_ACCEPTABLE", "Formato não aceito",
                    "O formato de resposta solicitado não está disponível."}),
            Map.entry(409, new String[] {"CONFLICT", "Conflito",
                    "A operação conflita com o estado atual do recurso."}),
            Map.entry(410, new String[] {"GONE", "Recurso expirado",
                    "O recurso solicitado não está mais disponível."}),
            Map.entry(413, new String[] {"PAYLOAD_TOO_LARGE", "Arquivo muito grande",
                    "O arquivo enviado excede o tamanho máximo permitido."}),
            Map.entry(415, new String[] {"UNSUPPORTED_MEDIA_TYPE", "Tipo de conteúdo não suportado",
                    "O tipo de conteúdo enviado não é aceito neste endereço."}),
            Map.entry(429, new String[] {"TOO_MANY_REQUESTS", "Muitas requisições",
                    "Aguarde alguns instantes antes de tentar novamente."}),
            Map.entry(500, new String[] {"INTERNAL_ERROR", "Erro interno",
                    "Ocorreu um erro inesperado. Tente novamente mais tarde."}),
            Map.entry(503, new String[] {"SERVICE_UNAVAILABLE", "Serviço indisponível",
                    "O serviço está temporariamente indisponível. Tente novamente mais tarde."}));

    private Problems() {
    }

    public static ProblemDetail of(HttpStatusCode status, String code, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("about:blank"));
        problem.setProperty(PROPERTY_CODE, code);
        return problem;
    }

    /** Problema padrão (em português) para o status informado. */
    public static ProblemDetail forStatus(HttpStatusCode status) {
        String[] d = DEFAULTS.get(status.value());
        if (d == null) {
            HttpStatus resolved = HttpStatus.resolve(status.value());
            boolean server = status.is5xxServerError();
            d = new String[] {
                    resolved != null ? resolved.name() : (server ? "INTERNAL_ERROR" : "BAD_REQUEST"),
                    server ? "Erro interno" : "Requisição inválida",
                    server ? "Ocorreu um erro inesperado. Tente novamente mais tarde."
                            : "Não foi possível processar a requisição."};
        }
        return of(status, d[0], d[1], d[2]);
    }
}
