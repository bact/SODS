// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.net.URI;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class EmptyCellGridTest {

    @Test
    public void cellsNeverWrittenHaveAStyleAndAnEmptyListOfLinks() {
        Sheet sheet = new Sheet("A", 2, 3);
        sheet.getRange(0, 1).setFontBold(true);
        sheet.getRange(0, 1).addLinkedValue(new LinkedValue("text", URI.create("https://example.com/")));

        Style[][] styles = sheet.getDataRange().getStyles();
        List<LinkedValue>[][] links = sheet.getDataRange().getLinkedValues();
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 3; column++) {
                boolean written = row == 0 && column == 1;
                assertEquals(styles[row][column].isBold(), written);
                assertEquals(links[row][column].size(), written ? 1 : 0);
            }
        }
        styles[1][1].setItalic(true); // a copy, as for other cells
        assertTrue(sheet.getRange(1, 1).getStyle().isDefault());
        assertTrue(sheet.getRange(1, 2).getStyle().isDefault());
    }
}
