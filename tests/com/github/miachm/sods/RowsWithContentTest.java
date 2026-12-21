// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.File;
import java.net.URI;

import static org.testng.Assert.assertEquals;

public class RowsWithContentTest {

    @Test
    public void emptyRowsAreSkipped() {
        Sheet sheet = new Sheet("A", 10, 3);
        assertEquals(sheet.getFirstRowWithContent(), -1);
        assertEquals(sheet.getLastRowWithContent(), -1);

        sheet.getRange(5, 1).setValue("x"); // after and before runs of empty rows
        assertEquals(sheet.getFirstRowWithContent(), 5);
        assertEquals(sheet.getLastRowWithContent(), 5);
    }

    @Test
    public void valuesFormulasAnnotationsAndLinksAreContent() {
        Sheet sheet = new Sheet("A", 10, 3);
        sheet.getRange(1, 0).setStyle(new Style()); // a style alone is not content
        sheet.getRange(9, 2).setStyle(new Style());
        sheet.getRange(2, 1).setValue("x");
        assertEquals(sheet.getFirstRowWithContent(), 2);
        assertEquals(sheet.getLastRowWithContent(), 2);

        sheet.getRange(4, 0).setFormula("=1+1");
        assertEquals(sheet.getLastRowWithContent(), 4);
        sheet.getRange(6, 2).setAnnotation(new OfficeAnnotation("note", null));
        assertEquals(sheet.getLastRowWithContent(), 6);
        sheet.getRange(8, 1).addLinkedValue(new LinkedValue("site", URI.create("http://example.com/")));
        assertEquals(sheet.getLastRowWithContent(), 8);
    }

    @Test
    public void mergedCellsUseTheirTopLeftContent() {
        Sheet sheet = new Sheet("A", 5, 2);
        sheet.getRange(2, 0).setValue("hidden by the merge");
        sheet.getRange(1, 0, 2, 1).merge();
        assertEquals(sheet.getFirstRowWithContent(), -1);
        assertEquals(sheet.getLastRowWithContent(), -1);

        sheet.getRange(1, 0).setValue("x");
        assertEquals(sheet.getFirstRowWithContent(), 1);
        assertEquals(sheet.getLastRowWithContent(), 2);
    }

    @Test
    public void styledRepeatedRowsInAFileAreSkipped() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/trailingFillerRows.ods"));
        Sheet data = spread.getSheet("Data"); // a value, then a million styled empty rows
        assertEquals(data.getFirstRowWithContent(), 0);
        assertEquals(data.getLastRowWithContent(), 0);
        Sheet empty = spread.getSheet("Empty");
        assertEquals(empty.getFirstRowWithContent(), -1);
        assertEquals(empty.getLastRowWithContent(), -1);
    }
}
