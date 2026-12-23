// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import java.util.regex.Pattern;

/** Reads the data styles of a file as a DataFormat. */
class DataFormatParser {
    private static final Pattern BARE_IN_NUMBER = Pattern.compile("[ $\u20ac\u00a3\u00a5\\p{L}&&[^E]]*");
    private static final Pattern BARE_IN_DATE = Pattern.compile("[ :/.,()0-9\\x80-\\uFFFF-]*");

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
                return isPlainText(reader) ? DataFormat.TEXT : null;
            case "number:date-style":
            case "number:time-style":
                return readDateTime(reader);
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

    private static DataFormat readDateTime(XmlReaderInstance reader) {
        if ("false".equals(reader.getAttribValue("number:truncate-on-overflow"))) {
            return null; // more than 24 hours
        }
        boolean isUsEnglish = isUsEnglish(reader);
        StringBuilder pattern = new StringBuilder();
        StringBuilder text = new StringBuilder(); // can be in several elements
        int hours = -1;
        boolean isAmPm = false;
        XmlReaderInstance part;
        while ((part = reader.nextElement()) != null) {
            if (isText(part)) {
                text.append(readText(part));
                continue;
            }
            pattern.append(quote(text.toString(), BARE_IN_DATE));
            text.setLength(0);
            String field = readField(part);
            if (field == null || (!isUsEnglish && field.matches("MMM.*|[EQa].*|.*S"))) {
                return null; // names or a decimal separator of another language or country
            }
            if (part.getTag().equals("number:hours")) {
                hours = pattern.length();
            }
            isAmPm |= part.getTag().equals("number:am-pm");
            pattern.append(field);
        }
        pattern.append(quote(text.toString(), BARE_IN_DATE));
        if (isAmPm && hours >= 0) {
            for (int i = hours; i < pattern.length() && pattern.charAt(i) == 'H'; i++) {
                pattern.setCharAt(i, 'h');
            }
        }
        try {
            return DataFormat.dateTime(pattern.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isPlainText(XmlReaderInstance reader) {
        XmlReaderInstance part = reader.nextElement();
        return part != null && part.getTag().equals("number:text-content") && reader.nextElement() == null;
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
        boolean isLong = "long".equals(part.getAttribValue("number:style"));
        if (part.getAttribValue("number:calendar") != null) {
            return null;
        }
        switch (part.getTag()) {
            case "number:year":
                return isLong ? "yyyy" : "yy";
            case "number:month":
                return ("true".equals(part.getAttribValue("number:textual")) ? "MMM" : "M") + (isLong ? "M" : "");
            case "number:day":
                return isLong ? "dd" : "d";
            case "number:day-of-week":
                return isLong ? "EEEE" : "EEE";
            case "number:quarter":
                return isLong ? "QQQQ" : "QQQ";
            case "number:hours":
                return isLong ? "HH" : "H";
            case "number:minutes":
                return isLong ? "mm" : "m";
            case "number:seconds":
                return readSeconds(isLong ? "ss" : "s", part.getAttribValue("number:decimal-places"));
            case "number:am-pm":
                return "a";
            default:
                return null;
        }
    }

    private static String readSeconds(String seconds, String decimalPlaces) {
        if (decimalPlaces == null || decimalPlaces.equals("0")) {
            return seconds;
        }
        if (!decimalPlaces.matches("[1-9]")) {
            return null;
        }
        return seconds + ".SSSSSSSSS".substring(0, 1 + Integer.parseInt(decimalPlaces));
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
        return quote(text, BARE_IN_NUMBER);
    }

    private static String quote(String text, Pattern bare) {
        if (text.equals("'")) {
            return "''";
        }
        return bare.matcher(text).matches() ? text : "'" + text.replace("'", "''") + "'";
    }
}
