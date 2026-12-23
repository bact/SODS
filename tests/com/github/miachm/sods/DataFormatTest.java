// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;

public class DataFormatTest {

    @Test
    public void formatsAreSavedAndLoaded() throws Exception {
        String[] numbers = {"0", "0.00", "000", "#.00", "#,##0", "#,##0.00", "00,000.0", "0.0%", "%0", "0 %",
                "$#,##0.00", "€ 0.00", "0.00 kg", "'E'0", "'10% '0", "%0'%'", "0' it''s'"};
        String[] dates = {"dd/MM/yyyy", "d.M.yy", "EEEE, d MMMM yyyy", "EEE d MMM", "QQQ yy", "QQQQ", "HH:mm:ss",
                "H:m", "hh:mm a", "a h", "mm:ss.SSS", "yyyy-MM-dd'T'HH:mm", "d' o''clock'", "H''m", "yyyy年M月d日"};
        List<DataFormat> formats = new ArrayList<>(Arrays.asList(DataFormat.TEXT, DataFormat.ISO_DATE));
        for (String pattern : numbers) {
            formats.add(DataFormat.number(pattern));
        }
        for (String pattern : dates) {
            formats.add(DataFormat.dateTime(pattern));
        }
        Sheet sheet = new Sheet("A", 1, formats.size());
        for (int i = 0; i < formats.size(); i++) {
            sheet.getRange(0, i).setStyle(style(formats.get(i)));
        }

        Sheet loaded = saveAndLoad(sheet);
        for (int i = 0; i < formats.size(); i++) {
            assertEquals(loaded.getRange(0, i).getStyle().getDataFormat(), formats.get(i));
        }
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
        assertEquals(read("date", "<number:day/><number:text>a</number:text><number:text>b</number:text>"),
                DataFormat.dateTime("d'ab'"));
        assertEquals(read("date", "<number:year/><number:text>'</number:text><number:text>T</number:text>"
                + "<number:day/>"), DataFormat.dateTime("yy'''T'd"));
        assertNull(read("date", "number:automatic-order='true'", "<number:day/>"));
        assertNull(read("date", "number:language='de'", "<number:month number:textual='true'/>")); // Okt
        assertEquals(read("date", "number:language='de'", "<number:month/>"), DataFormat.dateTime("M"));
        assertNull(read("time", "number:language='de'", "<number:seconds number:decimal-places='1'/>")); // 9,1
        assertNull(read("text", "<number:text>@</number:text>"));
        assertNull(read("date", "<number:day/><number:era/>"));
        assertNull(read("date", "<number:year number:calendar='buddhist'/>"));
        assertNull(read("time", "<number:minutes/>"));
        assertNull(read("time", "<number:seconds number:decimal-places='10'/>"));
        assertNull(read("time", " number:truncate-on-overflow='false'", "<number:hours/>"));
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
        cell.setStyle(style(DataFormat.dateTime("dd/MM/yyyy")));
        cell.setValue(LocalDate.of(2026, 10, 5));
        assertEquals(cell.getStyle().getDataFormat(), DataFormat.dateTime("dd/MM/yyyy"));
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
