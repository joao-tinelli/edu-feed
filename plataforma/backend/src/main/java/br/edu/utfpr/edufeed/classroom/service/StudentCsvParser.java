package br.edu.utfpr.edufeed.classroom.service;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.classroom.web.CsvRejectedLineDto;
import br.edu.utfpr.edufeed.common.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class StudentCsvParser {

    public static final Pattern RA_PATTERN = Pattern.compile("^[0-9]{7}$");

    public record CandidateRow(int lineNumber, String rawLine, String name, String ra) {
    }

    public record ParseResult(List<CandidateRow> candidates, List<CsvRejectedLineDto> rejected) {
    }

    public ParseResult parse(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw invalidFile("O arquivo CSV enviado está vazio.");
        }

        String decoded = decodeUtf8(rawBytes);
        if (!decoded.isEmpty() && decoded.charAt(0) == '\uFEFF') {
            decoded = decoded.substring(1);
        }

        List<String> lines = new ArrayList<>(Arrays.asList(decoded.split("\\R", -1)));
        while (!lines.isEmpty() && lines.getLast().isBlank()) {
            lines.removeLast();
        }

        if (lines.isEmpty()) {
            throw invalidFile("O arquivo CSV enviado está vazio.");
        }

        String headerLine = lines.getFirst();
        String[] headerCols = headerLine.split(";", -1);
        if (headerCols.length != 2
                || !headerCols[0].trim().equalsIgnoreCase("nome")
                || !headerCols[1].trim().equalsIgnoreCase("ra")) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CSV_HEADER",
                    "Cabeçalho CSV inválido",
                    "O arquivo CSV deve usar o separador ';' e iniciar pelo cabeçalho 'nome;ra'.");
        }

        if (lines.size() == 1) {
            throw invalidFile("O arquivo CSV não contém linhas de alunos após o cabeçalho.");
        }

        List<CandidateRow> candidates = new ArrayList<>();
        List<CsvRejectedLineDto> rejected = new ArrayList<>();
        Set<String> seenRas = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String rawLine = lines.get(i);
            if (rawLine.isBlank()) {
                rejected.add(new CsvRejectedLineDto(lineNumber, rawLine, "Linha em branco."));
                continue;
            }
            String[] parts = rawLine.split(";", -1);
            if (parts.length != 2) {
                rejected.add(new CsvRejectedLineDto(
                        lineNumber,
                        rawLine,
                        "Formato inválido: informe exatamente duas colunas ('nome;ra') separadas por ';'."));
                continue;
            }
            String name = parts[0].trim();
            String ra = parts[1].trim();
            if (name.isEmpty()) {
                rejected.add(new CsvRejectedLineDto(lineNumber, rawLine, "O nome do aluno é obrigatório."));
                continue;
            }
            if (name.length() > 150) {
                rejected.add(new CsvRejectedLineDto(
                        lineNumber,
                        rawLine,
                        "O nome do aluno deve ter no máximo 150 caracteres."));
                continue;
            }
            if (!RA_PATTERN.matcher(ra).matches()) {
                rejected.add(new CsvRejectedLineDto(
                        lineNumber,
                        rawLine,
                        "O RA deve conter exatamente 7 dígitos numéricos."));
                continue;
            }
            if (!seenRas.add(ra)) {
                rejected.add(new CsvRejectedLineDto(
                        lineNumber,
                        rawLine,
                        "RA " + ra + " duplicado no próprio arquivo CSV."));
                continue;
            }
            candidates.add(new CandidateRow(lineNumber, rawLine, name, ra));
        }

        return new ParseResult(candidates, rejected);
    }

    private static String decodeUtf8(byte[] rawBytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(rawBytes))
                    .toString();
        } catch (CharacterCodingException ex) {
            throw invalidFile("O arquivo CSV deve estar codificado em UTF-8.");
        }
    }

    private static ApiException invalidFile(String detail) {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CSV_FILE",
                "Arquivo CSV inválido",
                detail);
    }
}
