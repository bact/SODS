package com.github.miachm.sods;

import org.testng.annotations.Test;

import static org.testng.AssertJUnit.assertEquals;
import static org.testng.AssertJUnit.assertNull;
import static org.testng.AssertJUnit.assertTrue;

public class CellIteratorTest {

    @Test
    public void testRangeBeginIteratesOnlyWithinBounds() {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(5);

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 5; j++) {
                sheet.getRange(i, j).setValue(i*j);
            }
        }

        int[] visited = {0};
        Range range = sheet.getRange(1, 1, 2, 3); // rows 1..2, cols 1..3
        range.forEach((cell) -> {
            int expectedRow = 1 + (visited[0] / 3);
            int expectedCol = 1 + (visited[0] % 3);
            assertEquals(cell.getRow(), expectedRow);
            assertEquals(cell.getColumn(), expectedCol);
            assertEquals(cell.getValue(), expectedRow*expectedCol);

            visited[0]++;
        });

        assertEquals(visited[0], 6);
    }

    @Test
    public void testChangesAreKeptWhenTheConsumerEditsOtherCells() {
        Sheet sheet = new Sheet("A", 5, 5);
        sheet.getRange(3, 1, 1, 4).forEach(cell -> {
            int column = cell.getColumn();
            cell.setValue(column);
            sheet.getRange(column - 1, 4 - column).setValue("other"); // splits stored rows and cells above
            sheet.getRange(3, 0).setValue("first");
            cell.setFormula("=" + column);
        });

        assertEquals("first", sheet.getRange(3, 0).getValue());
        for (int column = 1; column < 5; column++) {
            assertEquals(column, sheet.getRange(3, column).getValue());
            assertEquals("=" + column, sheet.getRange(3, column).getFormula());
        }
        assertEquals("other", sheet.getRange(2, 1).getValue());
        assertNull(sheet.getRange(4, 4).getValue());
    }

    @Test
    public void testWritesFollowTheirPositionWhenTheConsumerMovesCells() {
        Sheet sheet = new Sheet("A", 5, 6);
        sheet.getRange(2, 3, 2, 2).forEach(cell -> {
            cell.setValue("v" + cell.getRow() + cell.getColumn());
            if (cell.getColumn() == 3 && cell.getRow() == 2) {
                sheet.getRange(2, 0).setValue("left"); // splits the stored cells before this one
            } else if (cell.getColumn() == 4 && cell.getRow() == 2) {
                sheet.deleteColumn(1);
            } else if (cell.getColumn() == 3) {
                sheet.deleteRow(0);
            }
            cell.setFormula("=" + cell.getRow() + cell.getColumn());
        });
        assertEquals("=23", sheet.getRange(1, 2).getFormula());
        assertEquals("v24", sheet.getRange(1, 3).getValue()); // moved one column left, then one row up
        assertEquals("=24", sheet.getRange(1, 4).getFormula());
        assertEquals("v33", sheet.getRange(2, 3).getValue());
        assertEquals("=33", sheet.getRange(3, 3).getFormula());
        assertEquals("v34", sheet.getRange(3, 4).getValue());
    }

    @Test
    public void testStyleOfANeverWrittenCell() {
        Sheet sheet = new Sheet("A", 1, 2);
        sheet.getDataRange().forEach(cell -> {
            Style style = cell.getStyle();
            style.setBold(true);
            cell.setStyle(style);
        });
        assertTrue(sheet.getRange(0, 1).getStyle().isBold());
    }

    @Test
    public void testRangeSet() {
        Sheet sheet = new Sheet("A");
        sheet.appendRows(4);
        sheet.appendColumns(5);

        Style style = new Style();
        style.setBold(true);

        sheet.getDataRange().forEach((cell) -> {
            cell.setValue(cell.getRow()*cell.getColumn());
            cell.setStyle(style);
        });

        sheet.getDataRange().forEach((cell) -> {
            assertEquals(cell.getStyle(), style);
            assertEquals(cell.getValue(), cell.getRow()*cell.getColumn());
        });
    }
}

