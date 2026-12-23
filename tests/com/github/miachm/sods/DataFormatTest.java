// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;

public class DataFormatTest {

    @Test
    public void formatsAreSavedAndLoaded() throws Exception {
        String[] patterns = {"0", "0.00", "000", "#.00", "#,##0", "#,##0.00", "00,000.0", "0.0%", "%0", "0 %",
                "$#,##0.00", "€ 0.00", "0.00 kg", "'E'0", "'10% '0", "%0'%'", "0' it''s'"};
        Sheet sheet = new Sheet("A", 1, patterns.length + 2);
        for (int i = 0; i < patterns.length; i++) {
            sheet.getRange(0, i).setStyle(style(DataFormat.number(patterns[i])));
            sheet.getRange(0, i).setValue(0.5);
        }
        sheet.getRange(0, patterns.length).setStyle(style(DataFormat.TEXT));
        sheet.getRange(0, patterns.length + 1).setStyle(style(DataFormat.ISO_DATE));

        Sheet loaded = saveAndLoad(sheet);
        for (int i = 0; i < patterns.length; i++) {
            assertEquals(loaded.getRange(0, i).getStyle().getDataFormat(), DataFormat.number(patterns[i]));
        }
        assertEquals(loaded.getRange(0, patterns.length).getStyle().getDataFormat(), DataFormat.TEXT);
        assertEquals(loaded.getRange(0, patterns.length + 1).getStyle().getDataFormat(), DataFormat.ISO_DATE);
    }

    @Test
    public void formatsThatAPatternCanNotTellAreNotRead() throws Exception {
        String number = "<number:number number:decimal-places='2' number:min-integer-digits='1'/>";
        assertEquals(read("number", number), DataFormat.number("0.00"));
        assertNull(read("number", number.replace("decimal-places='2'", "grouping='false'"))); // as many as needed
        assertNull(read("number", number.replace("/>", " number:min-decimal-places='0'/>"))); // 0.##
        assertNull(read("number", number.replace("/>", " number:display-factor='1000'/>")));
        assertNull(read("number", number.replace("/>", " loext:min-decimal-places='0'/>")));
        assertNull(read("number", number.replace("/>", " loext:max-blank-integer-digits='1'/>"))); // ?0.00
        assertNull(read("number", number.replace("number:min-integer-digits='1'", "")));
        assertNull(read("number", number.replace("'1'", "'2000000000'")));
        assertNull(read("number", number + number));
        assertNull(read("number", number + "<number:year/>"));
        assertNull(read("currency", number));
        assertNull(read("number", number + "<style:map style:condition='value()&gt;=0'/>"));
        assertNull(read("number", "<style:text-properties fo:color='#ff0000'/>" + number));
        assertNull(read("number", number + "<number:text loext:blank-width-char=')'> </number:text>")); // 0.00_)
        assertNull(read("percentage", number)); // no percent sign
        assertNull(read("number", "number:language='de'", number)); // 1.234,50
        assertNull(read("number", "number:language='en' number:country='IN'", number)); // 12,34,567.80
        assertNull(read("number", "<number:currency-symbol>$</number:currency-symbol>" + number));
        assertEquals(read("number", number + "<number:text>1</number:text><number:text>'</number:text>"),
                DataFormat.number("0.00'1'''"));
    }

    @Test
    public void conditionalStylesCanHaveANumberFormat() throws Exception {
        Style owner = new Style();
        owner.addCondition(ConditionalFormat.conditionWhenValueIsGreater(style(DataFormat.number("0.00")), 1));
        Sheet sheet = new Sheet("A", 1, 1);
        sheet.getRange(0, 0).setStyle(owner);
        Style loaded = saveAndLoad(sheet).getRange(0, 0).getStyle();
        assertEquals(loaded.getConditions().get(0).getStyleApplied().getDataFormat(), DataFormat.number("0.00"));
    }

    @Test
    public void dataStyleAndDataFormatAreTheSameSetting() {
        Style style = style(DataFormat.TEXT);
        assertEquals(style.getDataStyle(), "@");
        style.setDataStyle(Style.ISO_DATE_DATA_STYLE);
        assertEquals(style.getDataFormat(), DataFormat.ISO_DATE);
        style.setDataFormat(DataFormat.number("0"));
        assertNull(style.getDataStyle());
        assertThrows(IllegalArgumentException.class, () -> style.setDataStyle("bad"));
        assertEquals(style, style(DataFormat.number("0")));
        style.setDataStyle(null);
        assertEquals(style, new Style());
    }

    @Test
    public void aDateDoesNotReplaceTheFormatOfItsCell() {
        Range cell = new Sheet("A", 1, 1).getRange(0, 0);
        cell.setStyle(style(DataFormat.number("0")));
        cell.setValue(LocalDate.of(2026, 10, 5));
        assertEquals(cell.getStyle().getDataFormat(), DataFormat.number("0"));
    }

    @Test(timeOut = 5000)
    public void longTextIsReadInLinearTime() {
        String quotes = new String(new char[200_000]).replace("\0", "''");
        assertEquals(NumberPattern.parse("0'a" + quotes + "'").suffix.length(), 200_001);
    }

    private static DataFormat read(String kind, String parts) throws Exception {
        return read(kind, "", parts);
    }

    private static DataFormat read(String kind, String attributes, String parts) throws Exception {
        String xml = "<styles xmlns:number='n' xmlns:style='s' xmlns:fo='f' xmlns:loext='l'>"
                + "<number:" + kind + "-style " + attributes + ">" + parts + "</number:" + kind + "-style></styles>";
        XmlReaderInstance reader = new XmlReaderEventImpl().load(new ByteArrayInputStream(xml.getBytes("UTF-8")));
        return DataFormatParser.parse(reader.nextElement("number:" + kind + "-style"));
    }

    private static Style style(DataFormat format) {
        Style style = new Style();
        style.setDataFormat(format);
        return style;
    }

    private static Sheet saveAndLoad(Sheet sheet) throws Exception {
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        return new SpreadSheet(new ByteArrayInputStream(out.toByteArray())).getSheet(0);
    }
}
