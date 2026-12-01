package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;

/** Runs of more than 10 000 repeated rows or cells. LibreOffice's trailing filler: bugs/loadFileInSODS.feature. */
public class LargeRepeatRoundTripTest {
    private static final String VALUE = "<table:table-cell office:value-type=\"string\"><text:p>v</text:p></table:table-cell>";
    private static final String EMPTY_ROWS = "<table:table-row table:number-rows-repeated=\"%d\"><table:table-cell/></table:table-row>";

    private static Sheet roundTrip(Sheet sheet) throws Exception {
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        return new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0);
    }

    private static Sheet load(String tableXml) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("mimetype"));
            zip.write("application/vnd.oasis.opendocument.spreadsheet".getBytes(StandardCharsets.US_ASCII));
            zip.putNextEntry(new ZipEntry("content.xml"));
            zip.write(("<office:document-content xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\""
                    + " xmlns:table=\"urn:oasis:names:tc:opendocument:xmlns:table:1.0\""
                    + " xmlns:text=\"urn:oasis:names:tc:opendocument:xmlns:text:1.0\""
                    + " xmlns:draw=\"urn:oasis:names:tc:opendocument:xmlns:drawing:1.0\""
                    + " xmlns:xlink=\"http://www.w3.org/1999/xlink\""
                    + " xmlns:style=\"urn:oasis:names:tc:opendocument:xmlns:style:1.0\""
                    + " xmlns:fo=\"urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0\">"
                    + "<office:automatic-styles><style:style style:name=\"ce1\" style:family=\"table-cell\">"
                    + "<style:text-properties fo:font-weight=\"bold\"/></style:style></office:automatic-styles>"
                    + "<office:body><office:spreadsheet><table:table table:name=\"T\">" + tableXml
                    + "</table:table></office:spreadsheet></office:body></office:document-content>").getBytes(StandardCharsets.UTF_8));
        }
        return new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0);
    }

    @Test
    public void dataAfterALongRunKeepsItsPosition() throws Exception {
        Sheet tall = new Sheet("A", 20001, 1);
        tall.getRange(20000, 0).setValue("bottom");
        assertEquals(roundTrip(tall).getRange(20000, 0).getValue(), "bottom");
        Sheet wide = new Sheet("B", 1, 10003);
        wide.getRange(0, 10002).setValue("far");
        assertEquals(roundTrip(wide).getRange(0, 10002).getValue(), "far");
    }

    @Test
    public void longRunsKeepTheirContent() throws Exception {
        Sheet sheet = new Sheet("A", 20002, 2); // saved as a run of 20 001 "x" rows
        sheet.getRange(0, 0, 20001, 1).setValue("x");
        sheet.getRange(20001, 1).setValue("y");
        Sheet read = roundTrip(sheet);
        assertEquals(read.getRange(20000, 0).getValue(), "x");
        assertEquals(read.getRange(20001, 1).getValue(), "y");
        Sheet wide = load("<table:table-row><table:table-cell table:number-columns-repeated=\"10001\""
                + " office:value-type=\"string\"><text:p>w</text:p></table:table-cell>" + VALUE + "</table:table-row>");
        assertEquals(wide.getRange(0, 10000).getValue(), "w");
        assertEquals(wide.getRange(0, 10001).getValue(), "v");
        Sheet image = load("<table:table-row>" + VALUE + "</table:table-row><table:table-row table:number-rows-repeated=\"20000\">"
                + "<table:table-cell><draw:frame><draw:image xlink:href=\"Pictures/p.png\"/></draw:frame></table:table-cell>"
                + "<table:table-cell table:number-columns-repeated=\"1024\"/></table:table-row>");
        assertEquals(image.getImages().get(0).getAnchorRow(), Integer.valueOf(1));
        assertEquals(image.getMaxColumns(), 1); // filler cells don't widen the sheet
        assertEquals(load("<table:table-row><table:table-cell table:number-columns-repeated=\"2147483647\" office:value-type="
                + "\"string\"><text:p>w</text:p></table:table-cell></table:table-row>").getMaxColumns(), 0); // past 16 384 columns
    }

    @Test(timeOut = 10000)
    public void repeatedRowsLoadFast() throws Exception {
        StringBuilder rows = new StringBuilder(); // 40 000 rows in short repeated runs
        for (int i = 0; i < 10000; i++)
            rows.append("<table:table-row table:number-rows-repeated=\"3\">").append(VALUE)
                    .append("<table:table-cell table:number-columns-repeated=\"5\"/>").append(VALUE).append("</table:table-row>")
                    .append("<table:table-row>").append(VALUE).append("</table:table-row>");
        Sheet sheet = load(rows.toString());
        assertEquals(sheet.getMaxRows(), 40000);
        assertEquals(sheet.getRange(39998, 0).getValue(), "v");
    }

    @Test
    public void lastContentRowIsKeptBeforeTrailingFiller() throws Exception {
        String tail = String.format(EMPTY_ROWS, 1048570) + String.format(EMPTY_ROWS, 1);
        String[] lastRows = {
                "<table:table-row table:visibility=\"collapse\"><table:table-cell/></table:table-row>",
                "<table:table-row table:default-cell-style-name=\"ce1\"><table:table-cell/></table:table-row>",
                "<table:table-row><table:table-cell table:style-name=\"ce1\"/></table:table-row>",
                "<table:table-row><table:table-cell><office:annotation><text:p>n</text:p></office:annotation>"
                        + "</table:table-cell></table:table-row>",
                "<table:table-row><table:table-cell table:number-columns-spanned=\"2\"/></table:table-row>",
                "<table:table-row><table:covered-table-cell/></table:table-row>",
                "<table:table-row><table:table-cell><draw:frame><draw:image xlink:href=\"Pictures/p.png\"/>"
                        + "</draw:frame></table:table-cell></table:table-row>"};
        for (String last : lastRows) {
            String first = last.contains("covered") // second row of a 2-row merge
                    ? "<table:table-row><table:table-cell table:number-rows-spanned=\"2\" office:value-type=\"string\">"
                            + "<text:p>v</text:p></table:table-cell></table:table-row>"
                    : "<table:table-row>" + VALUE + "<table:table-cell/></table:table-row>";
            assertEquals(load(first + last + tail).getMaxRows(), 2, last);
        }
    }

    @Test
    public void emptyRowsWithoutTrailingFillerAreKept() throws Exception {
        Sheet sheet = new Sheet("A", 10, 2);
        sheet.getRange(0, 0).setValue("top");
        assertEquals(roundTrip(sheet).getMaxRows(), 10);
        String row = "<table:table-row>" + VALUE + "</table:table-row>";
        assertEquals(load(row + String.format(EMPTY_ROWS, 20000) + row + String.format(EMPTY_ROWS, 2)).getMaxRows(), 20004);
    }

    @Test
    public void repeatCountOverflowIsRejected() {
        assertThrows(NotAnOdsException.class, () -> load("<table:table-row><table:table-cell table:number-columns-repeated="
                + "\"2000000000\"/><table:table-cell table:number-columns-repeated=\"2000000000\"/>" + VALUE + "</table:table-row>"));
        assertThrows(NotAnOdsException.class, () -> load(String.format(EMPTY_ROWS, 2000000000) + String.format(EMPTY_ROWS, 2000000000)));
        assertThrows(NotAnOdsException.class, () -> load("<table:table-row table:number-rows-repeated=\"3000000000\"/>"));
        assertThrows(NotAnOdsException.class, () -> load("<table:table-row><table:table-cell table:number-columns-repeated=\"3000000000\"/></table:table-row>"));
    }
}
