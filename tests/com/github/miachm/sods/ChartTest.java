package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.List;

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
    public void testChartTextsAreKept() throws Exception {
        Chart chart = new Chart();
        chart.setTitle("Sales\nper month");
        chart.setFooter("Source: a & b");
        chart.setLegend("Legend");
        chart.setXAxisLabel("Month");
        chart.setYAxisLabel("EUR");
        Sheet sheet = new Sheet("A", 1, 1);
        sheet.addChart(chart);
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);

        Chart read = saveAndLoad(spread).getSheet(0).getCharts().get(0);
        assertEquals("Sales\nper month", read.getTitle());
        assertEquals("Source: a & b", read.getFooter());
        assertEquals("Legend", read.getLegend());
        assertEquals("Month", read.getXAxisLabel());
        assertEquals("EUR", read.getYAxisLabel());
    }

    @Test
    public void testLegendWithoutTextIsKept() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/linechart.ods"));
        Chart read = saveAndLoad(spread).getSheet(0).getCharts().get(0);
        assertEquals("", read.getLegend());
        assertNull(read.getTitle());
        assertNull(read.getXAxisLabel());
    }

    @Test
    public void testParagraphsAndSecondaryAxisLabels() throws Exception {
        String xml = "<o:chart xmlns:o='urn:oasis:names:tc:opendocument:xmlns:office:1.0'"
                + " xmlns:chart='urn:oasis:names:tc:opendocument:xmlns:chart:1.0'"
                + " xmlns:table='urn:oasis:names:tc:opendocument:xmlns:table:1.0'"
                + " xmlns:text='urn:oasis:names:tc:opendocument:xmlns:text:1.0'><chart:chart chart:class='chart:bar'>"
                + "<chart:title><text:p>a<text:s/><text:span>b</text:span><text:tab/>c<text:line-break/>d</text:p><text:p>e</text:p></chart:title>"
                + "<chart:plot-area><chart:axis chart:dimension='x'><chart:title><text:p>x</text:p></chart:title>"
                + "<chart:categories table:cell-range-address='A.A1:A.A2'/></chart:axis>"
                + "<chart:axis chart:dimension='y' chart:name='primary-y'/>"
                + "<chart:axis chart:dimension='y' chart:name='secondary-y'><chart:title><text:p>no</text:p></chart:title>"
                + "</chart:axis></chart:plot-area></chart:chart></o:chart>";
        Sheet sheet = new Sheet("A", 1, 1);
        ChartObjectRegistry registry = new ChartObjectRegistry();
        registry.registerChartObject("Object 1", sheet, null);
        XmlReaderInstance content = new XmlReaderEventImpl().load(new ByteArrayInputStream(xml.getBytes("UTF-8")));
        new ChartParser(null, new SpreadSheet(), new OdsOptionParameters(), registry)
                .parseContent(content, "Object 1/content.xml");

        Chart chart = sheet.getCharts().get(0);
        assertEquals("a b\tc\nd\ne", chart.getTitle());
        assertEquals("x", chart.getXAxisLabel());
        assertEquals("A.A1:A.A2", chart.getCategoriesRangeAddress());
        assertNull(chart.getYAxisLabel());
    }

    private static SpreadSheet saveAndLoad(SpreadSheet spread) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        return new SpreadSheet(new ByteArrayInputStream(out.toByteArray()));
    }
}
