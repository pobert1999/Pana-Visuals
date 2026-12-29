package fun.enoughvisuals.ui.clickgui;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Locale-agnostic module search for ClickGUI.
 *
 * Searches translated and raw names/descriptions, module identifiers and
 * category labels. Query tokens may match across separate metadata fields.
 */
public final class ModuleSearchMatcher {
    private ModuleSearchMatcher() {
    }

    public static boolean matches(String query, String... values) {
        String needle = normalize(query);
        if (needle.isEmpty()) return true;

        StringBuilder haystack = new StringBuilder();
        if (values != null) {
            for (String value : values) {
                String normalized = normalize(value);
                if (normalized.isEmpty()) continue;
                if (!haystack.isEmpty()) haystack.append(' ');
                haystack.append(normalized);
            }
        }

        if (haystack.indexOf(needle) >= 0) return true;
        for (String token : needle.split(" ")) {
            if (!token.isEmpty() && haystack.indexOf(token) < 0) return false;
        }
        return true;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }
}
