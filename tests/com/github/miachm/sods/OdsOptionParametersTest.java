package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

import static org.testng.Assert.assertThrows;
import static org.testng.AssertJUnit.*;

public class OdsOptionParametersTest {

    @Test
    public void testLoadImagesDisabled() throws Exception {
        OdsOptionParameters options = new OdsOptionParameters();
        options.setLoadImages(false);
        SpreadSheet spread = new SpreadSheet(new File("resources/image.ods"), options);
        Sheet sheet = spread.getSheet(0);
        assertTrue(sheet.getImages().isEmpty());
    }

    @Test
    public void testLoadGraphsDisabled() throws Exception {
        OdsOptionParameters options = new OdsOptionParameters();
        options.setLoadGraphs(false);
        SpreadSheet spread = new SpreadSheet(new File("resources/bargraph.ods"), options);
        assertTrue(spread.getSheet(0).getCharts().isEmpty());
        Sheet sheet = spread.getSheet(0);
        assertTrue(sheet.getCharts().isEmpty());
    }

    @Test
    public void testMaxUncompressedSize() throws Exception {
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(new Sheet("A", 1, 1));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        long size = 0;
        for (byte[] entry : ZipPackageReader.readAll(new ByteArrayInputStream(out.toByteArray())).values()) {
            size += entry.length;
        }

        OdsOptionParameters options = new OdsOptionParameters();
        options.setMaxUncompressedSize(size);
        assertEquals(1, new SpreadSheet(new ByteArrayInputStream(out.toByteArray()), options).getNumSheets());
        options.setMaxUncompressedSize(size - 1);
        assertThrows(IOException.class, () -> new SpreadSheet(new ByteArrayInputStream(out.toByteArray()), options));
        assertThrows(IOException.class, () -> new SpreadSheet(new File("resources/image.ods"), options));
    }
}
