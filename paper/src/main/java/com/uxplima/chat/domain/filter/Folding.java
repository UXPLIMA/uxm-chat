package com.uxplima.chat.domain.filter;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Folding {

    private static final Map<Character, Character> LEET = Map.ofEntries(
            Map.entry('0', 'o'),
            Map.entry('1', 'i'),
            Map.entry('3', 'e'),
            Map.entry('4', 'a'),
            Map.entry('5', 's'),
            Map.entry('7', 't'),
            Map.entry('8', 'b'),
            Map.entry('9', 'g'),
            Map.entry('@', 'a'),
            Map.entry('$', 's'),
            Map.entry('!', 'i'),
            Map.entry('|', 'l'),
            Map.entry('€', 'e'),
            Map.entry('ı', 'i'));

    public record Word(String folded, int start, int end, boolean special) {}

    private Folding() {}

    public static List<Word> words(String text) {
        List<Word> words = new ArrayList<>();
        StringBuilder folded = new StringBuilder();
        int start = -1;
        int end = -1;
        boolean special = false;
        char last = 0;
        for (int at = 0; at < text.length(); at++) {
            char raw = Character.toLowerCase(text.charAt(at));
            char letter = fold(raw);
            if (letter == 0) {
                if (start >= 0) {
                    words.add(new Word(folded.toString(), start, end, special));
                    folded.setLength(0);
                    start = -1;
                    special = false;
                    last = 0;
                }
                continue;
            }
            if (start < 0) {
                start = at;
            }
            end = at + 1;
            special |= Character.isLetter(raw) && (raw < 'a' || raw > 'z');
            if (letter != last) {
                folded.append(letter);
                last = letter;
            }
        }
        if (start >= 0) {
            words.add(new Word(folded.toString(), start, end, special));
        }
        return joinSingleLetters(words);
    }

    public static String word(String word) {
        StringBuilder all = new StringBuilder();
        for (Word part : words(word)) {
            all.append(part.folded());
        }
        return all.toString();
    }

    public static boolean special(String word) {
        return words(word).stream().anyMatch(Word::special);
    }

    private static char fold(char raw) {
        char mapped = LEET.getOrDefault(raw, raw);
        String plain = Normalizer.normalize(String.valueOf(mapped), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        if (plain.isEmpty() || !Character.isLetter(plain.charAt(0))) {
            return 0;
        }
        return plain.charAt(0);
    }

    private static List<Word> joinSingleLetters(List<Word> words) {
        List<Word> joined = new ArrayList<>();
        int at = 0;
        while (at < words.size()) {
            Word first = words.get(at);
            int next = at + 1;
            if (first.folded().length() == 1) {
                while (next < words.size() && words.get(next).folded().length() == 1) {
                    next++;
                }
            }
            if (next - at < 2) {
                joined.add(first);
            } else {
                StringBuilder folded = new StringBuilder();
                boolean special = false;
                for (Word letter : words.subList(at, next)) {
                    folded.append(letter.folded());
                    special |= letter.special();
                }
                joined.add(new Word(
                        folded.toString(), first.start(), words.get(next - 1).end(), special));
            }
            at = next;
        }
        return joined;
    }
}
