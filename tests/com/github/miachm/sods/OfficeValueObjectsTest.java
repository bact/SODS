// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import org.testng.annotations.Test;

import java.util.Currency;

import static org.testng.Assert.assertEquals;

public class OfficeValueObjectsTest {
    private static final Currency EUR = Currency.getInstance("EUR");

    @Test
    public void currencyEqualityIsSymmetric() {
        OfficeCurrency[] all = {new OfficeCurrency(EUR, 1.0), new OfficeCurrency(null, 1.0),
                new OfficeCurrency(Currency.getInstance("USD"), 1.0), new OfficeCurrency(EUR, null)};
        for (int i = 0; i < all.length; i++)
            for (int j = 0; j < all.length; j++)
                assertEquals(all[i].equals(all[j]), i == j, i + " vs " + j);
    }

    @Test
    public void missingValuesPrintAsEmpty() {
        assertEquals(new OfficeCurrency(EUR, null).toString(), "");
        assertEquals(new OfficePercentage((Double) null).toString(), "");
    }
}
