package com.github.miachm.sods;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

class RangeAddressHelper {
    // the sheet, with its dot, is optional: $'My sheet'.$B$2
    private static final String CELL =
            "((?:\\$?(?:(?:'[^']*')++|[^\\s':]+))?\\.)?(\\$?)([A-Za-z]{1,3})(\\$?)([1-9][0-9]{0,7})";
    // or anything else up to the next space outside quotes
    private static final Pattern RANGE = Pattern.compile(CELL + "(?::" + CELL + ")?(?!\\S)|(?:'[^']*'|\\S)++");

    /**
     * Moves and resizes the ranges in a space separated list for rows or columns of a sheet inserted
     * (count > 0) or deleted (count < 0) at index. As in LibreOffice, a range whose cells are all deleted
     * stays as it is.
     */
    static String moveRanges(String ranges, String sheetName, boolean byRows, int index, int count) {
        if (ranges == null) {
            return null;
        }
        Matcher matcher = RANGE.matcher(ranges);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            boolean isMoved = matcher.group(5) != null
                    && isIn(matcher.group(1), sheetName) && isIn(matcher.group(6), sheetName);
            String moved = isMoved ? moveRange(matcher, byRows, index, count) : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(moved));
        }
        return matcher.appendTail(result).toString();
    }

    private static boolean isIn(String sheetPart, String sheetName) {
        if (sheetPart == null || sheetPart.equals(".")) {
            return true;
        }
        String name = sheetPart.substring(sheetPart.startsWith("$") ? 1 : 0, sheetPart.length() - 1);
        return unquoteSheetName(name).equals(sheetName);
    }

    private static String moveRange(Matcher matcher, boolean byRows, int index, int count) {
        boolean isCell = matcher.group(8) == null;
        String first = matcher.group(3) + matcher.group(5);
        A1NotationCord cord = new A1NotationCord(isCell ? first : first + ":" + matcher.group(8) + matcher.group(10));
        int start = byRows ? cord.getInitRow() : cord.getInitColumn();
        int end = 1 + (byRows ? cord.getLastRow() : cord.getLastColumn());
        int newStart = Sheet.moveIndex(start, index, count, false);
        int newEnd = Sheet.moveIndex(end, index, count, true);
        if (newStart == newEnd) {
            return matcher.group();
        }
        String moved = cell(matcher, 1, cord.getInitRow(), cord.getInitColumn(), byRows, newStart);
        return isCell ? moved
                : moved + ":" + cell(matcher, 6, cord.getLastRow(), cord.getLastColumn(), byRows, newEnd - 1);
    }

    /** The cell in the five groups from the given one, with its row or column replaced. */
    private static String cell(Matcher matcher, int group, int row, int column, boolean byRows, int moved) {
        String sheet = matcher.group(group) == null ? "" : matcher.group(group);
        return sheet + matcher.group(group + 1) + toColumnName(byRows ? column : moved)
                + matcher.group(group + 3) + ((byRows ? moved : row) + 1);
    }

    static String toColumnName(int column) {
        StringBuilder name = new StringBuilder();
        for (int rest = column; rest >= 0; rest = rest / 26 - 1) {
            name.insert(0, (char) ('A' + rest % 26));
        }
        return name.toString();
    }

    static SheetPart splitSheetPart(String part) {
        if (part == null) {
            return new SheetPart(null, "");
        }
        int dotIndex = part.lastIndexOf('.');
        if (dotIndex < 0) {
            return new SheetPart(null, part);
        }
        String sheetName = part.substring(0, dotIndex);
        String cellRef = part.substring(dotIndex + 1);
        return new SheetPart(sheetName, cellRef);
    }

    static String sanitizeA1(String cellRef) {
        if (cellRef == null) {
            return "";
        }
        return cellRef.replace("$", "");
    }

    static String unquoteSheetName(String sheetName) {
        if (sheetName == null) {
            return null;
        }
        String trimmed = sheetName.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("'") && trimmed.endsWith("'")) {
            String inner = trimmed.substring(1, trimmed.length() - 1);
            return inner.replace("''", "'");
        }
        return trimmed;
    }

    static class SheetPart {
        final String sheetName;
        final String cellRef;

        SheetPart(String sheetName, String cellRef) {
            this.sheetName = sheetName;
            this.cellRef = cellRef;
        }
    }
}
