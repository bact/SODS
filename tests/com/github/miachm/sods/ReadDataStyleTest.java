// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

public class ReadDataStyleTest {
    private static final String CELL_STYLE =
            "<style:style style:name='c' style:family='table-cell' style:data-style-name='N1'/>";
    private static final String ISO = "<number:year number:style='long'/><number:text>-</number:text>"
            + "<number:month number:style='long'/><number:text>-</number:text><number:day number:style='long'/>";

    @Test
    public void dataStylesAreKeptWhenLoading() throws Exception {
        Style text = new Style();
        text.setDataStyle(Style.PLAIN_DATA_STYLE);
        Style date = new Style();
        date.setDataStyle(Style.ISO_DATE_DATA_STYLE);
        Sheet sheet = new Sheet("A", 1, 2);
        sheet.getRange(0, 0).setStyle(text);
        sheet.setDefaultColumnCellStyle(1, date);
        sheet.getRange(0, 1).setValue(1);
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);

        Sheet loaded = new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0);
        assertEquals(loaded.getRange(0, 0).getStyle(), text);
        assertEquals(loaded.getRange(0, 1).getStyle(), date);
        // so that other cells of the column, saved without a style, are not shown as dates
        assertNull(loaded.getDefaultColumnCellStyle(1).getDataStyle());
    }

    @Test
    public void onlySupportedDataStylesAreRead() throws Exception {
        assertEquals(read("text", "<number:text-content/>"), "@");
        assertNull(read("text", "<number:text-content/><number:text> kg</number:text>"));
        assertEquals(read("date", ISO), "YYYY-MM-DD");
        assertNull(read("date", ISO.replace("month number:style='long'", "month")));
        assertNull(read("date", ISO.replace("month ", "month number:textual='true' ")));
        assertNull(read("date", ISO.replace("year ", "year number:calendar='buddhist' ")));
        assertNull(read("date", ISO + "<number:hours number:style='long'/>"));
        assertNull(read("date", "number:transliteration-format='&#3665;'", ISO));
        assertNull(read("date", "number:automatic-order='true'", ISO));
        assertNull(read("date", "<style:text-properties/>" + ISO));
        assertNull(read("date", "<number:text>YYYY-MM-DD</number:text>"));
        assertNull(read("text", "<number:text>@</number:text>"));
    }

    @Test
    public void onlyStylesThatNameADataStyleGetOne() throws Exception {
        StylesParser parser = new StylesParser(new OdsOptionParameters());
        parse(parser, "<number:date-style>" + ISO + "</number:date-style>"
                + "<style:style style:name='c' style:family='table-cell'/>");
        assertNull(parser.getCellStyle("c").getDataStyle());

        // content.xml can define a name again, as another kind of format
        parse(parser, "<number:date-style style:name='N1'>" + ISO + "</number:date-style>");
        parse(parser, "<number:number-style style:name='N1'/>" + CELL_STYLE);
        assertNull(parser.getCellStyle("c").getDataStyle());
    }

    private static String read(String kind, String parts) throws Exception {
        return read(kind, "", parts);
    }

    private static String read(String kind, String attributes, String parts) throws Exception {
        StylesParser parser = new StylesParser(new OdsOptionParameters());
        parse(parser, CELL_STYLE + "<number:" + kind + "-style style:name='N1' " + attributes + ">" + parts
                + "</number:" + kind + "-style>");
        return parser.getCellStyle("c").getDataStyle();
    }

    private static void parse(StylesParser parser, String styles) throws Exception {
        String xml = "<office:styles xmlns:office='o' xmlns:style='s' xmlns:number='n'>" + styles + "</office:styles>";
        parser.parseStyles(new XmlReaderEventImpl().load(new ByteArrayInputStream(xml.getBytes("UTF-8"))));
    }
}
