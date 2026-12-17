// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

final class XmlText {
    private XmlText() {
    }

    /**
     * Text for XML: line endings become \n, and characters XML 1.0 forbids (control characters,
     * U+FFFE, U+FFFF, unpaired surrogates) become U+FFFD. Tab, newline and surrogate pairs are kept.
     * Returns null for null.
     */
    static String clean(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.indexOf('\r') < 0 ? text : text.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder sb = null;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            boolean valid = c == '\t' || c == '\n' || (c >= 0x20 && c <= 0xD7FF) || (c >= 0xE000 && c <= 0xFFFD)
                    || (Character.isHighSurrogate(c) && i + 1 < normalized.length()
                        && Character.isLowSurrogate(normalized.charAt(i + 1)))
                    || (Character.isLowSurrogate(c) && i > 0 && Character.isHighSurrogate(normalized.charAt(i - 1)));
            if (!valid) {
                if (sb == null) {
                    sb = new StringBuilder(normalized.substring(0, i));
                }
                sb.append('\uFFFD');
            } else if (sb != null) {
                sb.append(c);
            }
        }
        return sb == null ? normalized : sb.toString();
    }
}
