// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.io.File;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class NamespacePrefixTest {

    @Test
    public void documentsMayUseAnyPrefix() throws Exception {
        // o:, t:, x:, s: and f: instead of office:, table:, text:, style: and fo:
        Range cell = new SpreadSheet(new File("resources/otherPrefixes.ods")).getSheet("Data").getRange(0, 0);
        assertEquals(cell.getValue(), "a  b");
        assertTrue(cell.getStyle().isBold());
    }
}
