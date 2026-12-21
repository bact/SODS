// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import java.io.File;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.function.Function;

/** Times single-cell reads; prints one Markdown table row per case. Setup is not timed. */
public class Bench {

    private static final int WARMUP = 3;
    private static final int RUNS = 15;

    public static void main(String[] args) throws Exception {
        String dir = args[0];
        time("Read every cell: 10,000 styled empty rows + 1 data row (10,001 x 5)",
                () -> load(dir + "/leading.ods"), Bench::scan, true);
        time("Read every cell: 10,000 distinct rows x 5",
                () -> load(dir + "/distinct.ods"), Bench::scan, false);
        time("Read every cell: 20 x 2000, built in memory", Bench::wide, Bench::scan, false);
        Sheet distinct = load(dir + "/distinct.ods");
        time("100,000 reads of the last row", () -> distinct, sheet -> {
            int n = 0;
            for (int i = 0; i < 100000; i++) {
                n += sheet.getRange(9999, i % 5).getValue() != null ? 1 : 0;
            }
            return n;
        }, false);
        time("Load Crime_Data_from_2023.ods", () -> null,
                sheet -> load("resources/Crime_Data_from_2023.ods").getMaxRows(), false);
    }

    private static Sheet load(String path) {
        try {
            return new SpreadSheet(new File(path)).getSheet(0);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Sheet wide() {
        Sheet sheet = new Sheet("W", 20, 2000);
        for (int r = 0; r < 20; r++) {
            for (int c = 0; c < 2000; c += 7) {
                sheet.getRange(r, c).setValue(r * c);
            }
        }
        return sheet;
    }

    private static Object scan(Sheet sheet) {
        int n = 0;
        for (int r = 0; r < sheet.getMaxRows(); r++) {
            for (int c = 0; c < sheet.getMaxColumns(); c++) {
                if (sheet.getRange(r, c).getValue() != null) {
                    n++;
                }
            }
        }
        return n;
    }

    private static void time(String name, Callable<Sheet> setup, Function<Sheet, Object> task, boolean showRows)
            throws Exception {
        long[] ns = new long[RUNS];
        String rows = "";
        for (int i = 0; i < WARMUP + RUNS; i++) {
            Sheet sheet = setup.call();
            int before = sheet == null ? 0 : sheet.getRowsInternal().size();
            System.gc();
            long start = System.nanoTime();
            task.apply(sheet);
            long elapsed = System.nanoTime() - start;
            if (i >= WARMUP) {
                ns[i - WARMUP] = elapsed;
            }
            if (showRows) {
                rows = "; stored rows " + before + " -> " + sheet.getRowsInternal().size();
            }
        }
        Arrays.sort(ns);
        System.out.println("| " + name + " | " + ms(ns[RUNS / 2]) + " (min " + ms(ns[0]) + ", max " + ms(ns[RUNS - 1]) + ")"
                + rows + " |");
    }

    private static String ms(long nanos) {
        return String.format("%.1f ms", nanos / 1e6);
    }
}
