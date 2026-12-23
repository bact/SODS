// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.testng.Assert.assertEquals;

public class EmbeddedObjectTest {

    @Test
    public void anEmbeddedSpreadsheetIsNotPartOfTheDocument() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            write(zip, "Object 1/content.xml", save("Embedded").get("content.xml"));
            for (Map.Entry<String, byte[]> entry : save("Main").entrySet()) {
                write(zip, entry.getKey(), entry.getValue());
            }
        }

        SpreadSheet spread = new SpreadSheet(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(spread.getNumSheets(), 1);
        assertEquals(spread.getSheet(0).getName(), "Main");
    }

    private static Map<String, byte[]> save(String name) throws Exception {
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(new Sheet(name, 1, 1));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        return ZipPackageReader.readAll(new ByteArrayInputStream(out.toByteArray()));
    }

    private static void write(ZipOutputStream zip, String name, byte[] data) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}
