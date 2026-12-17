package com.github.miachm.sods;

import org.testng.annotations.Test;

import static org.testng.AssertJUnit.*;

public class MergeCellsTest {
    @Test
    public void testGetMergedCells() {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(4);

        Range range = sheet.getRange(1,1);
        assertEquals(range.getMergedCells().length, 0);

        range = sheet.getRange(0,0,2,2);
        range.merge();
        range = sheet.getRange(2,2,2,2);
        range.merge();

        range = sheet.getRange(1,1);
        Range[] group = range.getMergedCells();
        assertEquals(group.length, 1);

        range = sheet.getDataRange();
        checkMergedCells(range);
    }


    @Test
    public void testMerge() {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(4);

        Range range = sheet.getRange(0,0,2,2);
        range.merge();
        range = sheet.getRange(2,2,2,2);
        range.merge();

        Range[] group = range.getMergedCells();
        assertEquals(group.length, 1);

        range = sheet.getDataRange();
        checkMergedCells(range);

        try {
            range.merge();
        }
        catch (AssertionError e) {}

        range = sheet.getDataRange();
        checkMergedCells(range);
    }

    private void checkMergedCells(Range range)
    {
        Range[] group = range.getMergedCells();
        assertEquals(group.length, 2);
        assertEquals(group[0].getRow(), 0);
        assertEquals(group[0].getColumn(), 0);
        assertEquals(group[0].getLastRow(), 1);
        assertEquals(group[0].getLastColumn(), 1);

        assertEquals(group[1].getRow(), 2);
        assertEquals(group[1].getColumn(), 2);
        assertEquals(group[1].getLastRow(), 3);
        assertEquals(group[1].getLastColumn(), 3);
    }

    @Test
    public void split()
    {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(4);

        Range range = sheet.getRange(0,0,2,2);
        range.merge();
        range = sheet.getRange(2,2,2,2);
        range.merge();

        range = sheet.getRange(0,0,2,2);
        range.split();
        assertEquals(sheet.getDataRange().getMergedCells().length, 1);

        range = sheet.getRange(0,0,2,2);
        range.merge();
        range = sheet.getRange(0,0,4,4);
        range.split();
        assertEquals(sheet.getDataRange().getMergedCells().length, 0);
    }

    @Test
    public void isPartOfMerge()
    {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(4);

        Range range = sheet.getRange(0,0,2,2);
        range.merge();

        assertTrue(sheet.getDataRange().isPartOfMerge());
        assertFalse(sheet.getRange(2, 2, 2, 2).isPartOfMerge());

        assertTrue(sheet.getRange(1, 1).isPartOfMerge());
        assertTrue(sheet.getRange(1, 1, 2, 2).isPartOfMerge());
    }

    @Test
    public void mergedAreaMovesWithInsertedAndDeletedRowsAndColumns() {
        Sheet sheet = new Sheet("S", 8, 8);
        sheet.getRange(3, 2, 2, 2).merge();
        sheet.deleteRow(0);
        assertEquals(2, sheet.getRange(2, 2).getMergedCells()[0].getRow());
        sheet.insertRowsBefore(0, 3);
        assertEquals(5, sheet.getRange(5, 2).getMergedCells()[0].getRow());
        sheet.deleteColumn(0);
        assertEquals(1, sheet.getRange(5, 1).getMergedCells()[0].getColumn());
        sheet.insertColumnsBefore(0, 2);
        Range merged = sheet.getRange(5, 3).getMergedCells()[0];
        assertEquals(3, merged.getColumn());
        assertEquals(2, merged.getNumRows());
        assertEquals(2, merged.getNumColumns());
    }
}
