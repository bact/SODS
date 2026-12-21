// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import java.io.File;
import java.util.Arrays;
import java.util.concurrent.Callable;

/** Times single-cell reads; prints one Markdown table row per case. */
public class Bench {

    private static final int WARMUP = 3;
    private static final int RUNS = 7;

    public static void main(String[] args) throws Exception {
        String dir = args[0];
        Sheet leading = load(dir + "/leading.ods");
        time("Load, then read every cell: 10,000 styled empty rows + 1 data row (10,001 x 5)",
                () -> scan(load(dir + "/leading.ods")), leading);
        time("Load, then read every cell: 10,000 distinct rows x 5", () -> scan(load(dir + "/distinct.ods")), null);
        time("Build in memory, then read every cell: 20 x 2000", () -> scan(wide()), null);
        Sheet distinct = load(dir + "/distinct.ods");
        time("100,000 reads of the last row", () -> {
            int n = 0;
            for (int i = 0; i < 100000; i++) {
                n += distinct.getRange(9999, i % 5).getValue() != null ? 1 : 0;
            }
            return n;
        }, null);
        time("Load Crime_Data_from_2023.ods", () -> load("resources/Crime_Data_from_2023.ods").getMaxRows(), null);
    }

    private static Sheet load(String path) throws Exception {
        return new SpreadSheet(new File(path)).getSheet(0);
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

    private static int scan(Sheet sheet) {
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

    private static void time(String name, Callable<Object> task, Sheet storedRows) throws Exception {
        long[] ms = new long[RUNS];
        for (int i = 0; i < WARMUP + RUNS; i++) {
            long start = System.nanoTime();
            task.call();
            if (i >= WARMUP) {
                ms[i - WARMUP] = (System.nanoTime() - start) / 1000000;
            }
        }
        Arrays.sort(ms);
        String rows = "";
        if (storedRows != null) {
            int before = storedRows.getRowsInternal().size();
            scan(storedRows);
            rows = "; stored rows " + before + " -> " + storedRows.getRowsInternal().size();
        }
        System.out.println("| " + name + " | " + ms[RUNS / 2] + " ms (min " + ms[0] + ")" + rows + " |");
    }
}
