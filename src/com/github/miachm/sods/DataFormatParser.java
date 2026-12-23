// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

/** Reads the data styles of a file as a DataFormat. */
class DataFormatParser {
    /** The format, null if DataFormat does not support it. */
    static DataFormat parse(XmlReaderInstance reader) {
        if (reader.getAttribValue("number:transliteration-format") != null // digits of another script
                || "true".equals(reader.getAttribValue("number:automatic-order"))) { // the order of the locale
            return null;
        }
        switch (reader.getTag()) {
            case "number:number-style":
            case "number:percentage-style":
                return readNumber(reader);
            case "number:text-style":
                return readFields(reader, DataFormat.TEXT);
            case "number:date-style":
                return readFields(reader, DataFormat.ISO_DATE);
            default:
                return null;
        }
    }

    private static DataFormat readNumber(XmlReaderInstance reader) {
        if (!isUsEnglish(reader)) {
            return null; // with the separators of another language or country
        }
        boolean isPercentage = reader.getTag().equals("number:percentage-style");
        String digits = null;
        StringBuilder prefix = new StringBuilder();
        StringBuilder suffix = new StringBuilder();
        XmlReaderInstance part;
        while ((part = reader.nextElement()) != null) {
            if (isText(part)) {
                (digits == null ? prefix : suffix).append(readText(part));
                continue;
            }
            if (digits != null || !part.getTag().equals("number:number")) {
                return null;
            }
            digits = readDigits(part);
            if (digits == null) {
                return null;
            }
        }
        if (digits == null) {
            return null;
        }
        String pattern = quote(prefix.toString(), isPercentage) + digits
                + quote(suffix.toString(), isPercentage && prefix.indexOf("%") < 0);
        try {
            DataFormat format = DataFormat.number(pattern);
            return NumberPattern.parse(pattern).percentage == isPercentage ? format : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** If the format is for the language of Java's patterns, or for that of the user. */
    private static boolean isUsEnglish(XmlReaderInstance reader) {
        String language = reader.getAttribValue("number:language");
        String country = reader.getAttribValue("number:country");
        return (language == null || language.equals("en")) && (country == null || country.equals("US"))
                && reader.getAttribValue("number:rfc-language-tag") == null;
    }

    /** The expected format, null if the parts are not those of its pattern. */
    private static DataFormat readFields(XmlReaderInstance reader, DataFormat expected) {
        StringBuilder pattern = new StringBuilder();
        XmlReaderInstance part;
        while ((part = reader.nextElement()) != null) {
            boolean isText = isText(part);
            String field = isText ? readText(part) : readField(part);
            if (field == null || (isText && !field.equals("-"))) {
                return null;
            }
            pattern.append(field);
        }
        return pattern.toString().equals(expected.getPattern()) ? expected : null;
    }

    /** If it is plain text. LibreOffice shows spaces for text with the attribute. */
    private static boolean isText(XmlReaderInstance part) {
        return part.getTag().equals("number:text") && part.getAttribValue("loext:blank-width-char") == null;
    }

    private static String readText(XmlReaderInstance reader) {
        StringBuilder text = new StringBuilder();
        XmlReaderInstance part;
        while ((part = reader.nextElement(XmlReaderInstance.CHARACTERS)) != null) {
            text.append(part.getContent());
        }
        return text.toString();
    }

    private static String readField(XmlReaderInstance part) {
        if (part.getTag().equals("number:text-content")) {
            return DataFormat.TEXT.getPattern();
        }
        boolean isLong = "long".equals(part.getAttribValue("number:style"))
                && !"true".equals(part.getAttribValue("number:textual"))
                && part.getAttribValue("number:calendar") == null;
        if (!isLong) {
            return null;
        }
        switch (part.getTag()) {
            case "number:year":
                return "yyyy";
            case "number:month":
                return "MM";
            case "number:day":
                return "dd";
            default:
                return null;
        }
    }

    /** Such as #,##0.00, null if the digits can not be told by such a pattern. */
    private static String readDigits(XmlReaderInstance part) {
        String decimals = part.getAttribValue("number:decimal-places");
        String minDecimals = part.getAttribValue("number:min-decimal-places");
        String minDigits = part.getAttribValue("number:min-integer-digits");
        if (decimals == null || minDigits == null || (minDecimals != null && !minDecimals.equals(decimals))
                || part.getAttribValue("loext:min-decimal-places") != null
                || part.getAttribValue("loext:max-blank-integer-digits") != null
                || part.getAttribValue("number:max-blank-integer-digits") != null
                || part.getAttribValue("number:decimal-replacement") != null
                || part.getAttribValue("number:display-factor") != null) {
            return null;
        }
        int zeros;
        int decimalPlaces;
        try {
            zeros = Integer.parseInt(minDigits);
            decimalPlaces = Integer.parseInt(decimals);
        } catch (NumberFormatException e) {
            return null;
        }
        if (zeros < 0 || zeros > NumberPattern.MAX_INTEGER_ZEROS
                || decimalPlaces < 0 || decimalPlaces > NumberPattern.MAX_FRACTION_ZEROS) {
            return null;
        }
        boolean isGrouped = "true".equals(part.getAttribValue("number:grouping"));
        StringBuilder digits = new StringBuilder();
        for (int i = Math.max(zeros, isGrouped ? 4 : 1); i > 0; i--) {
            digits.append(i > zeros ? '#' : '0');
            if (isGrouped && i > 1 && i % 3 == 1) {
                digits.append(',');
            }
        }
        for (int i = 0; i < decimalPlaces; i++) {
            digits.append(i == 0 ? ".0" : "0");
        }
        return digits.toString();
    }

    /** Quotes text where the pattern needs it. The first % of a percentage is its sign. */
    private static String quote(String text, boolean isPercentage) {
        int sign = isPercentage ? text.indexOf('%') : -1;
        if (sign >= 0) {
            return quote(text.substring(0, sign), false) + "%" + quote(text.substring(sign + 1), false);
        }
        return text.matches("[ $\u20ac\u00a3\u00a5\\p{L}&&[^E]]*") ? text : "'" + text.replace("'", "''") + "'";
    }
}
