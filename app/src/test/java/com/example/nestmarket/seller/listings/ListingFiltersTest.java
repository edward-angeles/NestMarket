package com.example.nestmarket.seller.listings;

import com.example.nestmarket.data.models.Listing;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ListingFiltersTest {

    @Test
    public void allFilterKeepsEveryListing() {
        List<Listing> listings = sampleListings();

        assertEquals(3, ListingFilters.apply(listings, ListingFilters.ALL).size());
        assertEquals(0, ListingFilters.apply(null, ListingFilters.ALL).size());
        assertEquals(0, ListingFilters.apply(Collections.emptyList(), ListingFilters.ALL).size());
    }

    @Test
    public void statusFiltersKeepMatchingListings() {
        List<Listing> listings = sampleListings();

        List<Listing> pending = ListingFilters.apply(listings, ListingFilters.PENDING);
        List<Listing> active = ListingFilters.apply(listings, ListingFilters.ACTIVE);
        List<Listing> sold = ListingFilters.apply(listings, ListingFilters.SOLD);

        assertEquals(1, pending.size());
        assertEquals("Pending chair", pending.get(0).title);
        assertEquals(1, active.size());
        assertEquals("Active sofa", active.get(0).title);
        assertEquals(1, sold.size());
        assertEquals("Sold table", sold.get(0).title);
    }

    @Test
    public void onlyActiveListingsWithoutReservationCanBeDeleted() {
        assertTrue(ListingFilters.canDelete(listing("Active sofa", "Active", null, 0L)));
        assertFalse(ListingFilters.canDelete(listing("Pending chair", "Pending", null, 0L)));
        assertFalse(ListingFilters.canDelete(listing("Sold table", "Sold", null, 0L)));
        assertFalse(ListingFilters.canDelete(
                listing("Reserved sofa", "Active", "buyer", System.currentTimeMillis() + 60_000L)
        ));
        assertFalse(ListingFilters.canDelete(null));
    }

    private static List<Listing> sampleListings() {
        return Arrays.asList(
                listing("Active sofa", "Active", null, 0L),
                listing("Pending chair", "Pending", null, 0L),
                listing("Sold table", "Sold", null, 0L)
        );
    }

    private static Listing listing(String title, String status, String reservationBuyerId,
                                   long reservationExpiresAtMillis) {
        return new Listing(
                title,
                "seller",
                title,
                "40",
                status,
                "Seating",
                "Good",
                "Nice",
                "Montreal",
                Collections.emptyList(),
                1L,
                reservationBuyerId,
                reservationExpiresAtMillis
        );
    }
}
