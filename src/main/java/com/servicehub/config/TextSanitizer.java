package com.servicehub.config;

import org.apache.commons.text.StringEscapeUtils;

/** Escape de HTML nos campos de texto livre (Mapa §8): description, notes, comment, bio. */
public final class TextSanitizer {

    private TextSanitizer() {
    }

    public static String escape(String value) {
        return value == null ? null : StringEscapeUtils.escapeHtml4(value);
    }
}
