// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;

import static org.testng.Assert.assertEquals;

public class MergedCellsRoundTripTest {

    @Test
    public void mergesAndTheirNeighboursSurviveSaveAndLoad() throws Exception {
        Sheet sheet = new Sheet("M", 6, 5);
        sheet.getRange(0, 0).setValue("title");
        sheet.getRange(0, 4).setValue("after");
        sheet.getRange(1, 3).setValue("z");
        sheet.getRange(0, 0, 2, 3).merge();
        sheet.getRange(3, 0).setValue("v");
        sheet.getRange(3, 0, 2, 2).merge();
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        Sheet read = new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0);

        assertEquals(Arrays.deepToString(read.getDataRange().getValues()), Arrays.deepToString(sheet.getDataRange().getValues()));
        assertEquals(read.getRange(0, 0).getMergedCells()[0].getNumColumns(), 3);
        assertEquals(read.getRange(0, 0).getMergedCells()[0].getNumRows(), 2);
        assertEquals(read.getRange(3, 0).getMergedCells()[0].getNumRows(), 2);
    }
}
