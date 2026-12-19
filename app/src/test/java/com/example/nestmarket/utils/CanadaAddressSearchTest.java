package com.example.nestmarket.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CanadaAddressSearchTest {

    @Test
    public void canadaCountryCodeIsAccepted() {
        assertTrue(CanadaAddressSearch.isCanadaCountryCode("CA"));
        assertTrue(CanadaAddressSearch.isCanadaCountryCode("ca"));
    }

    @Test
    public void otherCountryCodesAreRejected() {
        assertFalse(CanadaAddressSearch.isCanadaCountryCode("US"));
        assertFalse(CanadaAddressSearch.isCanadaCountryCode(""));
        assertFalse(CanadaAddressSearch.isCanadaCountryCode(null));
    }
}
