package com.zwezensky.backend.source;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeVisitor;

import java.util.Set;

public final class PostingText {

    private static final Set<String> SPACED_TAGS = Set.of("p", "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol");

    private PostingText() {
    }

    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Visible text of an HTML fragment, or null when it has none. */
    public static String htmlToText(String html) {
        return html == null ? null : textOf(Jsoup.parse(html));
    }

    /**
     * Visible text of parsed HTML, or null when it has none. Keeps the line breaks a reader would see:
     * paragraphs, headings, and lists are set apart by a blank line, and list items start with "- ".
     */
    public static String textOf(Element html) {
        LineBreakingVisitor visitor = new LineBreakingVisitor();
        html.traverse(visitor);
        return blankToNull(visitor.text.toString());
    }

    private static final class LineBreakingVisitor implements NodeVisitor {

        private final StringBuilder text = new StringBuilder();
        // True right after "- ", so a paragraph inside a list item stays on the dash's line.
        private boolean atListItemStart;

        @Override
        public void head(Node node, int depth) {
            if (node instanceof TextNode textNode) {
                appendText(textNode.text().replace('\u00A0', ' '));
            } else if (node instanceof Element element) {
                if (element.nameIs("br")) {
                    endLine(trailingLineBreaks() + 1);
                } else {
                    endBlock(element);
                }
                if (element.nameIs("li") && element.hasText()) {
                    text.append("- ");
                    atListItemStart = true;
                }
            }
        }

        @Override
        public void tail(Node node, int depth) {
            if (node instanceof Element element) {
                endBlock(element);
            }
        }

        private void appendText(String words) {
            boolean afterSpace = text.isEmpty() || Character.isWhitespace(text.charAt(text.length() - 1));
            String added = afterSpace ? words.stripLeading() : words;
            if (added.isEmpty() == false) {
                text.append(added);
                atListItemStart = false;
            }
        }

        private void endBlock(Element element) {
            if (element.isBlock()) {
                boolean insideListItem = element.parent() != null && element.parent().nameIs("li");
                endLine(SPACED_TAGS.contains(element.normalName()) && insideListItem == false ? 2 : 1);
            }
        }

        private void endLine(int lineBreaks) {
            if (text.isEmpty() || atListItemStart) {
                return;
            }
            while (text.charAt(text.length() - 1) == ' ') {
                text.setLength(text.length() - 1);
            }
            text.append("\n".repeat(Math.max(0, Math.min(lineBreaks, 2) - trailingLineBreaks())));
        }

        private int trailingLineBreaks() {
            int count = 0;
            while (count < text.length() && text.charAt(text.length() - 1 - count) == '\n') {
                count++;
            }
            return count;
        }
    }
}
