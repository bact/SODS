package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;

import static org.testng.AssertJUnit.*;

public class ChartTest {

    @Test
    public void testReadBarChart() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/bargraph.ods"));
        List<Chart> charts = spread.getSheet(0).getCharts();

        assertFalse(charts.isEmpty());
        Chart chart = charts.get(0);

        assertEquals("bar", chart.getType());
        assertNotNull(chart.getSheet());
        assertEquals("Sheet1", chart.getSheet().getName());
        assertEquals(1, chart.getSheet().getCharts().size());
        assertEquals(chart, chart.getSheet().getCharts().get(0));
        Range categoriesRange = chart.getCategoriesRangeObject();
        Object[][] categories = categoriesRange.getValues();
        assertEquals(12, categories.length);
        assertEquals("January", categories[0][0]);
        assertEquals("December", categories[11][0]);

        assertEquals(1, chart.getSeries().size());
        ChartSeries series = chart.getSeries().get(0);
        Range valuesRange = series.getValuesRangeObject();
        Object[][] values = valuesRange.getValues();
        assertEquals(12, values.length);
        assertEquals(452d, ((Number) values[0][0]).doubleValue());
        assertEquals(1300d, ((Number) values[11][0]).doubleValue());
    }

    @Test
    public void testReadLineChart() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/linechart.ods"));
        List<Chart> charts = spread.getSheet(0).getCharts();

        assertFalse(charts.isEmpty());
        Chart chart = charts.get(0);

        assertEquals("line", chart.getType());
        assertNotNull(chart.getSheet());
        assertEquals("Sheet1", chart.getSheet().getName());
        assertEquals(1, chart.getSheet().getCharts().size());
        assertEquals(chart, chart.getSheet().getCharts().get(0));
        Range categoriesRange = chart.getCategoriesRangeObject();
        Object[][] categories = categoriesRange.getValues();
        assertEquals(12, categories.length);
        assertEquals("January", categories[0][0]);
        assertEquals("December", categories[11][0]);

        assertEquals(1, chart.getSeries().size());
        ChartSeries series = chart.getSeries().get(0);
        Range valuesRange = series.getValuesRangeObject();
        Object[][] values = valuesRange.getValues();
        assertEquals(12, values.length);
        assertEquals(452d, ((Number) values[0][0]).doubleValue());
        assertEquals(1300d, ((Number) values[11][0]).doubleValue());
    }

    @Test
    public void testLiveChartRanges() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/bargraph.ods"));
        Chart chart = spread.getSheet(0).getCharts().get(0);
        ChartSeries series = chart.getSeries().get(0);
        Range valuesRange = series.getValuesRangeObject();

        valuesRange.getCell(0, 0).setValue(999d);
        valuesRange.getCell(11, 0).setValue(1111d);

        File out = File.createTempFile("sods-live-chart", ".ods");
        out.deleteOnExit();
        spread.save(out);

        SpreadSheet reloaded = new SpreadSheet(out);
        Chart reloadedChart = reloaded.getSheet(0).getCharts().get(0);
        ChartSeries reloadedSeries = reloadedChart.getSeries().get(0);
        Range reloadedValues = reloadedSeries.getValuesRangeObject();
        Object[][] values = reloadedValues.getValues();

        assertEquals(999d, ((Number) values[0][0]).doubleValue());
        assertEquals(1111d, ((Number) values[11][0]).doubleValue());
    }

    @Test
    public void rangesFollowInsertedAndDeletedRowsAndColumns() {
        // expected results are what LibreOffice does
        assertEquals("A.$B$4:A.$B$6", rangeAfter(sheet -> sheet.insertRowBefore(0)));
        assertEquals("A.$B$4:A.$B$6", rangeAfter(sheet -> sheet.insertRowBefore(2)));
        assertEquals("A.$B$3:A.$B$7", rangeAfter(sheet -> sheet.insertRowsBefore(3, 2)));
        assertEquals("A.$B$3:A.$B$5", rangeAfter(sheet -> sheet.insertRowAfter(4)));
        assertEquals("A.$B$2:A.$B$4", rangeAfter(sheet -> sheet.deleteRow(0)));
        assertEquals("A.$B$3:A.$B$4", rangeAfter(sheet -> sheet.deleteRow(2)));
        assertEquals("A.$B$3:A.$B$4", rangeAfter(sheet -> sheet.deleteRow(4)));
        assertEquals("A.$B$3:A.$B$5", rangeAfter(sheet -> sheet.deleteRows(2, 3))); // nothing left: unchanged
        assertEquals("A.$C$3:A.$C$5", rangeAfter(sheet -> sheet.insertColumnBefore(1)));
        assertEquals("A.$A$3:A.$A$5", rangeAfter(sheet -> sheet.deleteColumn(0)));
    }

    @Test
    public void rangesAreMovedInAnyNotation() {
        assertEquals("B3", RangeAddressHelper.moveRanges("B2", "A", true, 0, 1));
        assertEquals(".B3:.$B5", RangeAddressHelper.moveRanges(".B2:.$B4", "A", true, 0, 1));
        assertEquals("AA1", RangeAddressHelper.moveRanges("Z1", "A", false, 0, 1));
        assertEquals("$'It''s a. b:c'.B3 C.B2 A1", RangeAddressHelper.moveRanges(
                "$'It''s a. b:c'.B2 C.B2 A1", "It's a. b:c", true, 1, 1)); // C is another sheet
        for (String other : new String[]{"", "A", "B:B", "local-table.B2", "#REF!", "x$B$2", "B0", "'a B2 c'.B2"}) {
            assertEquals(other, RangeAddressHelper.moveRanges(other, "A", true, 0, 1));
        }
        String quotes = new String(new char[100_000]).replace("\0", "'");
        assertEquals(quotes, RangeAddressHelper.moveRanges(quotes, "A", true, 0, 1));
    }

    private static String rangeAfter(Consumer<Sheet> edit) {
        Sheet sheet = new Sheet("A", 8, 4);
        Chart chart = new Chart();
        ChartSeries series = new ChartSeries();
        series.setValuesRangeAddress("A.$B$3:A.$B$5");
        series.setLabelRangeAddress("A.$B$3:A.$B$5");
        chart.addSeries(series);
        chart.setCategoriesRangeAddress("A.$B$3:A.$B$5");
        sheet.addChart(chart);
        edit.accept(sheet);
        assertEquals(series.getValuesRangeAddress(), series.getLabelRangeAddress());
        assertEquals(series.getValuesRangeAddress(), chart.getCategoriesRangeAddress());
        return series.getValuesRangeAddress();
    }
}
