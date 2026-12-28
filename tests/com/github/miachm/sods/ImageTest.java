package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

import static org.testng.AssertJUnit.*;

public class ImageTest {

    @Test
    public void testReadImage() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/image.ods"));
        Sheet sheet = spread.getSheet(0);
        List<SheetImage> images = sheet.getImages();

        assertEquals(1, images.size());
        SheetImage image = images.get(0);
        assertEquals("Pictures/1000000100000274000002C68DCA097E.png", image.getPath());
        assertEquals("image/png", image.getMimeType());
        assertNotNull(image.getData());
        assertEquals(Integer.valueOf(1), image.getAnchorRow());
        assertEquals(Integer.valueOf(1), image.getAnchorColumn());
        assertEquals("10.18cm", image.getWidth());
        assertEquals("11.509cm", image.getHeight());
        assertEquals("2.203cm", image.getX());
        assertEquals("0.425cm", image.getY());

        spread.save(new File("othercosita.ods"));
    }

    @Test
    public void imagesFollowInsertedAndDeletedRowsAndColumns() throws Exception {
        // the image is in B3; expected results are what LibreOffice does
        assertEquals("B4", imageCellAfter(sheet -> sheet.insertRowBefore(0)));
        assertEquals("B4", imageCellAfter(sheet -> sheet.insertRowBefore(2)));
        assertEquals("B3", imageCellAfter(sheet -> sheet.insertRowAfter(2)));
        assertEquals("B2", imageCellAfter(sheet -> sheet.deleteRow(0)));
        assertEquals("none", imageCellAfter(sheet -> sheet.deleteRow(2)));
        assertEquals("D3", imageCellAfter(sheet -> sheet.insertColumnsBefore(0, 2)));
        assertEquals("B3", imageCellAfter(sheet -> sheet.insertColumnAfter(1)));
        assertEquals("A3", imageCellAfter(sheet -> sheet.deleteColumn(0)));
        assertEquals("none", imageCellAfter(sheet -> sheet.deleteColumns(1, 2)));
        assertEquals("C3", imageCellAfter(sheet -> sheet.insertColumnBefore(1)));
    }

    @Test
    public void imagesLargerThanTheDeletedCellsAreKept() throws Exception {
        Consumer<Sheet> enlarge = sheet -> {
            sheet.getImages().get(0).setWidth("3cm"); // more than one column, less than two
            sheet.getImages().get(0).setHeight("0.8cm"); // the same for rows
        };
        assertEquals("B3", imageCellAfter(enlarge.andThen(sheet -> sheet.deleteRow(2))));
        assertEquals("B2", imageCellAfter(enlarge.andThen(sheet -> sheet.deleteRows(1, 2))));
        assertEquals("none", imageCellAfter(enlarge.andThen(sheet -> sheet.deleteRows(1, 3))));
        assertEquals("B2", imageCellAfter(enlarge.andThen(sheet -> {
            sheet.deleteRows(3, 3);
            sheet.deleteRow(2); // the last one
        })));
        assertEquals("B3", imageCellAfter(enlarge.andThen(sheet -> sheet.deleteColumn(1))));
        assertEquals("none", imageCellAfter(enlarge.andThen(sheet -> sheet.deleteColumns(1, 2))));
    }

    @Test
    public void imagesInMergedCellsAreSaved() throws Exception {
        assertEquals("B3", imageCellAfter(sheet -> sheet.getRange(1, 0, 2, 3).merge()));
    }

    @Test
    public void imagesInCellsNeverWrittenAreSaved() throws Exception {
        assertEquals("B3 B5 D5", imageCellAfter(sheet -> {
            for (int column = 1; column <= 3; column += 2) {
                SheetImage image = new SheetImage(new byte[]{1}, "image/png");
                image.setAnchorRow(4);
                image.setAnchorColumn(column);
                sheet.addImage(image);
            }
        }));
    }

    /** Edits a sheet with an image in B3, saves and loads it, and returns the cells of its images. */
    private static String imageCellAfter(Consumer<Sheet> edit) throws Exception {
        Sheet sheet = new Sheet("A", 6, 4);
        sheet.addImage(sheet.getRange(2, 1), new byte[]{1}, "image/png");
        edit.accept(sheet);
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        StringBuilder cells = new StringBuilder();
        for (SheetImage image : new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0).getImages()) {
            cells.append(cells.length() == 0 ? "" : " ")
                    .append((char) ('A' + image.getAnchorColumn())).append(image.getAnchorRow() + 1);
        }
        return cells.length() == 0 ? "none" : cells.toString();
    }
}
