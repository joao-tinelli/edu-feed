package br.edu.utfpr.edufeed.feedback.domain;

import br.edu.utfpr.edufeed.reading.domain.Mark;

public enum FeedbackExpectedOutcome {
    ACERTOU,
    ERROU,
    SEM_RESPOSTA;

    public static FeedbackExpectedOutcome fromMarkAndCorrectOption(Mark mark, String correctOption) {
        if (mark == null) {
            return SEM_RESPOSTA;
        }
        return switch (mark) {
            case BLANK, MULTIPLE, ILLEGIBLE -> SEM_RESPOSTA;
            case A, B, C, D, E -> mark.name().equals(correctOption) ? ACERTOU : ERROU;
        };
    }

    public static String nonConsiderationReason(Mark mark) {
        if (mark == null) {
            return "sem leitura";
        }
        return switch (mark) {
            case BLANK -> "em branco";
            case MULTIPLE -> "mais de uma alternativa marcada";
            case ILLEGIBLE -> "marcação ilegível";
            case A, B, C, D, E -> "";
        };
    }
}
