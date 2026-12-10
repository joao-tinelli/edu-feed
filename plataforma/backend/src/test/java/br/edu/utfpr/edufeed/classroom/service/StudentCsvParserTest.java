package br.edu.utfpr.edufeed.classroom.service;

import java.nio.charset.StandardCharsets;

import br.edu.utfpr.edufeed.common.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentCsvParserTest {

    private final StudentCsvParser parser = new StudentCsvParser();

    @Test
    void parsesValidUtf8WithBomAndReportsInvalidRowsByLineNumber() {
        String csv = "\uFEFFnome;ra\r\n"
                + "Ana Clara;1063269\r\n"
                + ";9020139\r\n"
                + "Bruno;12345\r\n"
                + "Carla;1063269\r\n"
                + "Daniel;0281266\r\n\r\n";

        StudentCsvParser.ParseResult res = parser.parse(csv.getBytes(StandardCharsets.UTF_8));

        assertThat(res.candidates()).hasSize(2);
        assertThat(res.candidates().get(0).ra()).isEqualTo("1063269");
        assertThat(res.candidates().get(1).ra()).isEqualTo("0281266");

        assertThat(res.rejected()).hasSize(3);
        assertThat(res.rejected().get(0).lineNumber()).isEqualTo(3);
        assertThat(res.rejected().get(1).lineNumber()).isEqualTo(4);
        assertThat(res.rejected().get(2).lineNumber()).isEqualTo(5);
    }

    @Test
    void rejectsEmptyWrongHeaderOrMalformedUtf8Files() {
        assertThatThrownBy(() -> parser.parse(new byte[0]))
                .isInstanceOf(ApiException.class);

        assertThatThrownBy(() -> parser.parse("nome,ra\nAna,1234567".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> parser.parse("nome;ra\n".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ApiException.class);

        assertThatThrownBy(() -> parser.parse(new byte[] {(byte) 0xFF, (byte) 0xFE}))
                .isInstanceOf(ApiException.class);
    }
}
