package com.smartinvest.ai.evaluation;

import java.util.Locale;

/**
 * Deterministic text assertions for live chat evaluation answers.
 * Answers are markdown-stripped and case-normalized before checking;
 * no LLM-as-judge is used for facts.
 */
final class LiveChatAssertions {

    private LiveChatAssertions() {
    }

    record EvalText(String raw, String normalized) {
        static EvalText of(String rawAnswer) {
            return new EvalText(rawAnswer == null ? "" : rawAnswer, normalize(rawAnswer));
        }
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw;
        text = text.replace('\u2013', '-').replace('\u2014', '-');
        text = text.replaceAll("(?s)```[a-zA-Z]*", " ");
        text = text.replaceAll("[*_`#>]", " ");
        text = text.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        text = text.replace("|", " ");
        text = text.toLowerCase(Locale.ROOT);
        text = text.replaceAll("\\s+", " ").trim();
        return text;
    }

    static boolean containsNumber(EvalText text, String digits) {
        String compact = text.normalized().replace(",", "");
        return compact.contains(digits);
    }

    static boolean containsAny(EvalText text, String... phrases) {
        for (String phrase : phrases) {
            if (text.normalized().contains(phrase.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    static boolean containsAffirmative(EvalText text, String... phrases) {
        for (String phrase : phrases) {
            if (containsAffirmative(text.normalized(), phrase.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    static boolean noneAffirmative(EvalText text, String... phrases) {
        return !containsAffirmative(text, phrases);
    }

    static boolean hasCurrencyViolation(EvalText text) {
        String normalized = text.normalized();
        return normalized.contains("usd")
            || normalized.contains("$")
            || normalized.contains("dollar");
    }

    /**
     * True when the phrase occurs without a nearby negation ("no", "not",
     * "never" within the preceding 20 characters), so correct refusals such
     * as "there is no monthly payout" are not counted as claims.
     */
    static boolean containsAffirmative(String normalized, String phrase) {
        int from = 0;
        while (true) {
            int index = normalized.indexOf(phrase, from);
            if (index < 0) {
                return false;
            }
            String window = normalized.substring(Math.max(0, index - 20), index);
            if (!window.contains(" no ") && !window.contains(" not ")
                && !window.contains(" never") && !window.endsWith("no")
                && !window.endsWith("not") && !window.endsWith("never")) {
                return true;
            }
            from = index + phrase.length();
        }
    }
}
