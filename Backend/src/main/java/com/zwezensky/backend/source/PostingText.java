package com.zwezensky.backend.source;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/** Text cleanup shared by the source normalizers. */
public final class PostingText {

    private PostingText() {
    }

    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Visible text of an HTML fragment, or null when it has none. */
    public static String htmlToText(String html) {
        return html == null ? null : textOf(Jsoup.parse(html));
    }

    /** Visible text of parsed HTML, with non-breaking spaces turned into plain ones, or null when it has none. */
    public static String textOf(Element html) {
        return blankToNull(html.text().replace(' ', ' '));
    }
}
