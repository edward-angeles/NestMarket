package com.example.nestmarket.data.models;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ListingLocationTest {

    @Test
    public void listingWithoutCoordinatesHasNoPickupPin() {
        Listing listing = new Listing(
                "Chair", "$40", "Active", "Seating", "Good", "Oak chair", "Montreal, QC");

        assertFalse(listing.hasPickupCoordinates());
        assertEquals("Montreal, QC", listing.pickupArea);
    }

    @Test
    public void listingWithCoordinatesHasPickupPin() {
        Listing listing = new Listing(
                "id", "seller", "Chair", "$40", "Active", "Seating", "Good",
                "Oak chair", "123 Queen St, Montreal, QC, Canada",
                45.5017, -73.5673, "place-123",
                null, 0L, null, 0L);

        assertTrue(listing.hasPickupCoordinates());
        assertEquals(45.5017, listing.pickupLat, 0.0001);
        assertEquals(-73.5673, listing.pickupLng, 0.0001);
        assertEquals("place-123", listing.pickupPlaceId);
    }

    @Test
    public void firestoreNumbersAreParsedAsCoordinates() {
        assertEquals(45.5, Listing.number(45.5), 0.0001);
        assertEquals(-73.0, Listing.number(-73L), 0.0001);
        assertNull(Listing.number("45.5"));
        assertNull(Listing.number(null));
    }
}
