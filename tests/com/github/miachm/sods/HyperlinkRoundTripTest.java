// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.testng.Assert.assertEquals;

public class HyperlinkRoundTripTest {

    private static SpreadSheet reload(SpreadSheet spread) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        spread.save(out);
        return new SpreadSheet(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    public void linksSurviveSaveAndLoad() throws Exception {
        Sheet sheet = new Sheet("S", 1, 1);
        LinkedValue a = new LinkedValue("site", new URI("http://example.com/"));
        LinkedValue b = new LinkedValue("other", sheet);
        sheet.getRange(0, 0).addLinkedValues(a);
        sheet.getRange(0, 0).addLinkedValue(b);
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(sheet);
        Range read = reload(spread).getSheet(0).getRange(0, 0);
        assertEquals(read.getLinkedValues()[0][0], Arrays.asList(a, b));
        assertEquals(read.getValue(), "site\nother");
        assertEquals(reload(reload(spread)).getSheet(0).getRange(0, 0).getLinkedValues()[0][0], Arrays.asList(a, b));
    }

    @Test
    public void linksFromLibreOfficeAreRead() throws Exception {
        Sheet sheet = new SpreadSheet(new File("resources/hyperlinks.ods")).getSheet(0);
        assertEquals(sheet.getRange(0, 0).getLinkedValues()[0][0],
                Collections.singletonList(new LinkedValue("site", new URI("http://example.com/"))));
        assertEquals(sheet.getRange(1, 0).getValue(), "see the site now"); // a link inside text keeps the text
        assertEquals(sheet.getRange(1, 0).getLinkedValues()[0][0], Collections.emptyList());
    }

    @Test
    public void onlyTextCellsKeepLinks() throws Exception {
        // column A names the type of the cell in column B, which holds a link to example.com
        Sheet sheet = new SpreadSheet(new File("resources/linksByCellType.ods")).getSheet(0);
        for (int row = 0; row < sheet.getMaxRows(); row++) {
            String type = (String) sheet.getRange(row, 0).getValue();
            boolean textCell = type.equals("string") || type.equals("no-type");
            assertEquals(!sheet.getRange(row, 1).getLinkedValues()[0][0].isEmpty(), textCell, type);
        }
    }

    @Test
    public void editingALinkCellKeepsTheEdit() throws Exception {
        SpreadSheet spread = new SpreadSheet(new File("resources/hyperlinks.ods"));
        spread.getSheet(0).getRange(0, 0).setValue("plain");
        Range read = reload(spread).getSheet(0).getRange(0, 0);
        assertEquals(read.getValue(), "plain");
        assertEquals(read.getLinkedValues()[0][0], Collections.emptyList());

        Range linked = new SpreadSheet(new File("resources/hyperlinks.ods")).getSheet(0).getRange(0, 0);
        linked.setFormula("=1+1");
        assertEquals(linked.getLinkedValues()[0][0], Collections.emptyList());
    }

    @Test
    public void linksWithoutTextKeepTheirLine() throws Exception {
        List<LinkedValue> links = Arrays.asList(new LinkedValue("", new URI("http://a/")),
                new LinkedValue("b", new URI("http://b/")));
        SpreadSheet spread = new SpreadSheet();
        spread.appendSheet(new Sheet("S", 1, 1));
        spread.getSheet(0).getRange(0, 0).setLinkedValues(links);
        Range read = reload(spread).getSheet(0).getRange(0, 0);
        assertEquals(read.getValue(), "\nb");
        assertEquals(read.getLinkedValues()[0][0], links);
    }
}
