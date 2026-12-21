// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import java.io.File;
import java.util.Arrays;
import java.util.function.Function;

/** Times three ways to find the first and last rows with a value; prints Markdown table rows. Loading is not timed. */
public class Bench {

    private static final int WARMUP = 3;
    private static final int RUNS = 15;

    public static void main(String[] args) {
        String[][] files = {
            {"leading.ods", "10,000 styled empty rows + 1 data row (10,001 x 5)"},
            {"distinct.ods", "10,000 rows with data (10,000 x 5)"},
            {"styled.ods", "No data: 5,000 styled rows x 50 styled cells"},
        };
        for (String[] file : files) {
            String path = args[0] + "/" + file[0];
            System.out.println("| **" + file[1] + "** | | |");
            time("Cell by cell with getRange(r, c).getValue()", path, Bench::cellByCell);
            time("getDataRange().getValues(), then scan", path, Bench::allValues);
            time("getFirstRowWithContent() + getLastRowWithContent()", path,
                    sheet -> new int[] {sheet.getFirstRowWithContent(), sheet.getLastRowWithContent()});
        }
    }

    private static int[] cellByCell(Sheet sheet) {
        int first = -1;
        for (int r = 0; r < sheet.getMaxRows() && first < 0; r++) {
            if (rowHasValue(sheet, r)) {
                first = r;
            }
        }
        int last = -1;
        for (int r = sheet.getMaxRows() - 1; r >= 0 && last < 0; r--) {
            if (rowHasValue(sheet, r)) {
                last = r;
            }
        }
        return new int[] {first, last};
    }

    private static boolean rowHasValue(Sheet sheet, int row) {
        for (int c = 0; c < sheet.getMaxColumns(); c++) {
            if (sheet.getRange(row, c).getValue() != null) {
                return true;
            }
        }
        return false;
    }

    private static int[] allValues(Sheet sheet) {
        Object[][] values = sheet.getDataRange().getValues();
        int first = -1;
        int last = -1;
        for (int r = 0; r < values.length; r++) {
            for (Object value : values[r]) {
                if (value != null) {
                    if (first < 0) {
                        first = r;
                    }
                    last = r;
                    break;
                }
            }
        }
        return new int[] {first, last};
    }

    private static Sheet load(String path) {
        try {
            return new SpreadSheet(new File(path)).getSheet(0);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void time(String name, String path, Function<Sheet, int[]> task) {
        long[] ns = new long[RUNS];
        int[] result = null;
        for (int i = 0; i < WARMUP + RUNS; i++) {
            Sheet sheet = load(path); // fresh each time: reading cells can change the sheet
            System.gc();
            long start = System.nanoTime();
            result = task.apply(sheet);
            long elapsed = System.nanoTime() - start;
            if (i >= WARMUP) {
                ns[i - WARMUP] = elapsed;
            }
        }
        Arrays.sort(ns);
        System.out.println("| " + name + " | " + ms(ns[RUNS / 2]) + " (min " + ms(ns[0]) + ", max " + ms(ns[RUNS - 1])
                + ") | " + result[0] + ", " + result[1] + " |");
    }

    private static String ms(long nanos) {
        return nanos < 1000000 ? String.format("%.0f us", nanos / 1e3) : String.format("%.1f ms", nanos / 1e6);
    }
}
