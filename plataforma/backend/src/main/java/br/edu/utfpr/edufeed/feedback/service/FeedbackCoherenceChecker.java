package br.edu.utfpr.edufeed.feedback.service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.utfpr.edufeed.feedback.domain.FeedbackExpectedOutcome;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.service.ScoreCalculator;
import br.edu.utfpr.edufeed.vlm.service.FeedbackVlmOutputParser.ParsedFeedbackItem;
import br.edu.utfpr.edufeed.vlm.service.ReadingVlmOutputParser;
import org.springframework.stereotype.Component;

/**
 * Checagem automática de coerência de um item de feedback pedagógico (Spec 15, CA-15.4, CA-15.5),
 * reproduzindo as mesmas regras e expressões regulares de {@code edufeed/coerencia.py}:
 * <ol>
 *   <li>{@code marcada}, {@code correta} e {@code resultado} iguais aos esperados;</li>
 *   <li>o parágrafo só cita letras permitidas (a correta e, se for letra A–E, a marcada);</li>
 *   <li>o parágrafo não afirma acerto quando o resultado esperado não é {@code ACERTOU}, nem afirma erro quando é.</li>
 * </ol>
 */
@Component
public class FeedbackCoherenceChecker {

    private static final Pattern RE_OPTION_MENTION = Pattern.compile(
            "(?:(?<![\\p{L}\\p{N}_])(?i:alternativas?|letras?|op[çc](?:[ãa]o|[õo]es|[õoã]o(?:es)?)|item|itens?|respostas?)\\s*\\(?([ABCDE])\\)?(?![\\p{L}\\p{N}_])"
                    + "|\\(([ABCDE])\\)"
                    + "|(?<![\\p{L}\\p{N}_])([ABCDE])\\)"
                    + "|(?<![\\p{L}\\p{N}_])(?:a|à)\\s+([ABCDE])(?=\\s*[.,;:!?]|\\s*$))",
            Pattern.UNICODE_CASE);

    private static final Pattern RE_CLAIMS_CORRECT = Pattern.compile(
            "(?<![\\p{L}\\p{N}_])("
                    + "parab[ée]ns"
                    + "|voc[êe]\\s+acertou"
                    + "|acertou\\s+(a|esta|essa)\\s+quest[ãa]o"
                    + "|sua\\s+resposta\\s+est[áa]\\s+correta"
                    + "|voc[êe]\\s+marcou\\s+a\\s+(alternativa\\s+)?correta"
                    + ")(?![\\p{L}\\p{N}_])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern RE_CLAIMS_WRONG = Pattern.compile(
            "(?<![\\p{L}\\p{N}_])("
                    + "voc[êe]\\s+errou"
                    + "|errou\\s+(a|esta|essa)\\s+quest[ãa]o"
                    + "|sua\\s+resposta\\s+est[áa]\\s+(errada|incorreta)"
                    + "|marcou\\s+(uma\\s+)?alternativa\\s+(errada|incorreta)"
                    + ")(?![\\p{L}\\p{N}_])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public record CoherenceCheckResult(
            boolean coherent,
            boolean fieldsMatch,
            boolean lettersAllowed,
            boolean assertionConsistent,
            Set<String> forbiddenLettersCited
    ) {
    }

    public CoherenceCheckResult checkItem(
            ParsedFeedbackItem item,
            Mark referenceMark,
            String expectedCorrectOption) {
        FeedbackExpectedOutcome expectedOutcome = FeedbackExpectedOutcome.fromMarkAndCorrectOption(
                referenceMark,
                expectedCorrectOption);
        if (item == null) {
            return new CoherenceCheckResult(false, false, false, false, Set.of());
        }

        String expectedMarkedPrompt = ReadingVlmOutputParser.mapDomainMarkToPrompt(referenceMark);
        boolean fieldsMatch = expectedMarkedPrompt.equals(item.marked())
                && expectedCorrectOption.equals(item.correct())
                && expectedOutcome.name().equals(item.outcome());

        Set<String> allowedLetters = new LinkedHashSet<>(2);
        allowedLetters.add(expectedCorrectOption);
        if (ScoreCalculator.isOptionLetter(referenceMark)) {
            allowedLetters.add(referenceMark.name());
        }

        String text = item.paragraph() == null ? "" : item.paragraph();
        Set<String> extraLetters = new TreeSet<>(citedLetters(text));
        extraLetters.removeAll(allowedLetters);
        boolean lettersAllowed = extraLetters.isEmpty();

        boolean claimsCorrect = RE_CLAIMS_CORRECT.matcher(text).find();
        boolean claimsWrong = RE_CLAIMS_WRONG.matcher(text).find();
        boolean assertionConsistent = (expectedOutcome != FeedbackExpectedOutcome.ACERTOU)
                ? !claimsCorrect
                : !claimsWrong;

        boolean coherent = fieldsMatch && lettersAllowed && assertionConsistent;
        return new CoherenceCheckResult(
                coherent,
                fieldsMatch,
                lettersAllowed,
                assertionConsistent,
                Set.copyOf(extraLetters));
    }

    public static Set<String> citedLetters(String text) {
        if (text == null || text.isEmpty()) {
            return Set.of();
        }
        Set<String> found = new TreeSet<>();
        Matcher matcher = RE_OPTION_MENTION.matcher(text);
        while (matcher.find()) {
            for (int g = 1; g <= matcher.groupCount(); g++) {
                String group = matcher.group(g);
                if (group != null) {
                    found.add(group);
                }
            }
        }
        return Set.copyOf(found);
    }
}
