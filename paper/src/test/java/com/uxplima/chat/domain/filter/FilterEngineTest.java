package com.uxplima.chat.domain.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import com.uxplima.chat.domain.filter.detect.Advert;
import com.uxplima.chat.domain.filter.detect.Duplicate;
import com.uxplima.chat.domain.filter.detect.Swear;
import org.junit.jupiter.api.Test;

class FilterEngineTest {

    private static final Instant NOW = Instant.parse("2026-10-29T12:00:00Z");

    private static FilterContext said(String text, List<String> ownRecent) {
        return new FilterContext(text, ownRecent, List.of(), List.of(), "global", NOW);
    }

    private static FilterEngine swearing() {
        return new FilterEngine(List.of(new Swear(
                Rule.of(FilterAction.CENSOR, 3),
                Set.of("fuck", "shit"),
                List.of(),
                Set.of("scunthorpe"),
                true,
                true,
                3)));
    }

    @Test
    void aServerAddressIsBlockedEvenWhenSpelledOut() {
        FilterEngine engine = new FilterEngine(List.of(new Advert(Rule.of(FilterAction.BLOCK, 5), Set.of())));

        assertThat(engine.check(said("come to play.example.net now", List.of())).blocked())
                .isTrue();
        assertThat(engine.check(said("come to play . example . net now", List.of()))
                        .blocked())
                .isTrue();
        assertThat(engine.check(said("come to example(dot)net now", List.of())).blocked())
                .isTrue();
    }

    @Test
    void anAllowedDomainAndPlainWordsPassTheAdvertFilter() {
        FilterEngine engine =
                new FilterEngine(List.of(new Advert(Rule.of(FilterAction.BLOCK, 5), Set.of("uxplima.com"))));

        assertThat(engine.check(said("read uxplima.com for the rules", List.of()))
                        .blocked())
                .isFalse();
        assertThat(engine.check(said("good game everyone", List.of())).detections())
                .isEmpty();
    }

    @Test
    void aSwearWordIsStarredAndTheLineGoesOut() {
        Verdict verdict = swearing().check(said("oh shit that hurt", List.of()));

        assertThat(verdict.blocked()).isFalse();
        assertThat(verdict.text()).doesNotContain("shit").contains("that hurt");
        assertThat(verdict.points()).isEqualTo(3);
    }

    @Test
    void aSwearWordHiddenBySpacesRepeatsOrDigitsIsStillCaught() {
        FilterEngine engine = swearing();

        assertThat(engine.check(said("f u c k", List.of())).detections()).isNotEmpty();
        assertThat(engine.check(said("fuuuuck", List.of())).detections()).isNotEmpty();
        assertThat(engine.check(said("sh1t", List.of())).detections()).isNotEmpty();
    }

    @Test
    void anAllowedWordThatHoldsASwearWordIsLeftAlone() {
        Verdict verdict = swearing().check(said("i live near scunthorpe", List.of()));

        assertThat(verdict.detections()).isEmpty();
        assertThat(verdict.text()).isEqualTo("i live near scunthorpe");
    }

    @Test
    void theSameLineAgainIsBlockedButAShortAllowedWordIsNot() {
        FilterEngine engine =
                new FilterEngine(List.of(new Duplicate(Rule.of(FilterAction.BLOCK, 1), 3, 0.85, Set.of("gg"))));

        assertThat(engine.check(said("anyone selling diamonds", List.of("anyone selling diamonds")))
                        .blocked())
                .isTrue();
        assertThat(engine.check(said("gg", List.of("gg"))).blocked()).isFalse();
        assertThat(engine.check(said("anyone selling iron", List.of("hello there")))
                        .blocked())
                .isFalse();
    }

    private static Set<String> shippedWords() throws java.io.IOException {
        Set<String> words = new java.util.HashSet<>();
        for (String file : List.of("/modules/filters/words/en.txt", "/modules/filters/words/tr.txt")) {
            try (var in = java.util.Objects.requireNonNull(FilterEngineTest.class.getResourceAsStream(file), file)) {
                new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                        .lines()
                        .map(String::strip)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .forEach(words::add);
            }
        }
        return words;
    }

    @Test
    void ordinaryEnglishPassesTheShippedWordLists() throws java.io.IOException {
        FilterEngine engine = new FilterEngine(List.of(
                new Swear(Rule.of(FilterAction.CENSOR, 3), shippedWords(), List.of(), Set.of(), false, true, 3)));

        for (String line : List.of(
                "I got it",
                "where are you",
                "nice picture",
                "the doctor is here",
                "I am king",
                "go cat",
                "kiss",
                "i need to pass this class")) {
            assertThat(engine.check(said(line, List.of())).detections())
                    .as(line)
                    .isEmpty();
        }
    }

    @Test
    void theShippedWordListsStillCatchTheirWords() throws java.io.IOException {
        FilterEngine engine = new FilterEngine(List.of(
                new Swear(Rule.of(FilterAction.CENSOR, 3), shippedWords(), List.of(), Set.of(), false, true, 3)));

        assertThat(engine.check(said("you are a göt", List.of())).text()).doesNotContain("göt");
        assertThat(engine.check(said("amk", List.of())).detections()).isNotEmpty();
        assertThat(engine.check(said("what the fucking hell", List.of())).text())
                .doesNotContain("fucking");
        assertThat(engine.check(said("k", List.of("c", "u", "f"))).detections())
                .as("spelt over lines")
                .isNotEmpty();
    }

    @Test
    void anOperatorPatternStarsTheRightLettersAfterATurkishCapitalI() {
        FilterEngine engine = new FilterEngine(List.of(new Swear(
                Rule.of(FilterAction.CENSOR, 3),
                Set.of(),
                List.of(java.util.regex.Pattern.compile("bad")),
                Set.of(),
                false,
                false,
                0)));

        assertThat(engine.check(said("İİİ bad word", List.of())).text()).isEqualTo("İİİ *** word");
    }
}
