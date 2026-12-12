package com.project.cyberassistant.document.processor;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.regex.Pattern;

@Component
public class TextNormalizer {

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cc}&&[^\\r\\n\\t]]");
    private static final Pattern HORIZONTAL_WHITESPACE = Pattern.compile("[ \\t\\x0B\\u00A0]+");
    private static final Pattern EXCESSIVE_NEWLINES = Pattern.compile("\\n{3,}");

    public String normalize(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String text = Normalizer.normalize(rawText, Normalizer.Form.NFC);
        text = text.replace("\r\n", "\n").replace("\r", "\n");
        text = CONTROL_CHARS.matcher(text).replaceAll("");
        text = HORIZONTAL_WHITESPACE.matcher(text).replaceAll(" ");
        text = EXCESSIVE_NEWLINES.matcher(text).replaceAll("\n\n");
        return text.trim();
    }

    public boolean isSubstantive(String normalizedText) {
        return normalizedText != null && normalizedText.length() >= 40;
    }
}
