package com.example.nestmarket.seller.listings;

import com.example.nestmarket.data.models.Listing;

import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard listing filters and the rule for when a listing can be deleted.
 */
public final class ListingFilters {

    public static final String ALL = "All";
    public static final String PENDING = "Pending";
    public static final String ACTIVE = "Active";
    public static final String SOLD = "Sold";

    private ListingFilters() {
    }

    public static List<Listing> apply(List<Listing> listings, String filter) {
        List<Listing> visible = new ArrayList<>();
        if (listings == null) {
            return visible;
        }
        for (Listing listing : listings) {
            if (listing != null && matches(listing, filter)) {
                visible.add(listing);
            }
        }
        return visible;
    }

    public static boolean matches(Listing listing, String filter) {
        if (listing == null) {
            return false;
        }
        if (filter == null || ALL.equals(filter)) {
            return true;
        }
        return filter.equals(listing.status);
    }

    public static boolean canDelete(Listing listing) {
        return listing != null
                && ACTIVE.equals(listing.status)
                && !listing.hasActiveReservation();
    }
}
