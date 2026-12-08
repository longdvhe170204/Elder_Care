package com.eldercare.backend.common.error.web;

import java.util.regex.Pattern;

/** Bỏ mã đặc tả trong ngoặc khỏi câu báo trước khi trả cho người dùng (NFR-02); phần khác trong ngoặc giữ nguyên. */
final class PlainMessage {

    private static final Pattern CODE = Pattern.compile("(?:feature\\s+\\d{3}\\s+|\\d{3}\\.)?"
            + "\\b(?:FR|BR|UC|DBR|CFG|NFR|Q)-[A-Za-z]?\\d[\\w-]*(?:\\s*(?:,|→)\\s*\\d+[a-z]?\\b)*");
    private static final Pattern PARENTHESES = Pattern.compile("(\\s*)\\(([^()]*)\\)");
    private static final Pattern EDGE_SEPARATORS = Pattern.compile("^[\\s,;]+|[\\s,;]+$");

    static String of(String message) {
        if (message == null) {
            return null;
        }
        return PARENTHESES.matcher(message).replaceAll(match -> {
            String inner = match.group(2);
            if (!CODE.matcher(inner).find()) {
                return java.util.regex.Matcher.quoteReplacement(match.group());
            }
            String rest =
                    EDGE_SEPARATORS.matcher(CODE.matcher(inner).replaceAll("")).replaceAll("");
            return rest.isEmpty() ? "" : java.util.regex.Matcher.quoteReplacement(match.group(1) + "(" + rest + ")");
        });
    }

    private PlainMessage() {}
}
