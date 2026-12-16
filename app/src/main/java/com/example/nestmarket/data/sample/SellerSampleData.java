package com.example.nestmarket.data.sample;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.SellerOrder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SellerSampleData {

    private SellerSampleData() {
    }

    public static List<Listing> listings() {
        return new ArrayList<>(Arrays.asList(
                new Listing("Modern Sofa", "$$$", "Active", "Sofas", "Like new",
                        "Comfortable accent chair. Clean, smoke-free home.", "Plateau Mont-Royal"),
                new Listing("Modern Sofa", "$$$", "Sold", "Sofas", "Good",
                        "Low profile sofa with light fabric.", "Mile End"),
                new Listing("Modern Sofa", "$$$", "Sold", "Sofas", "Fair",
                        "Compact sofa, pickup only.", "Ville-Marie"),
                new Listing("Oak side table", "$85", "Active", "Tables", "Like new",
                        "Solid oak side table. Small marks on one leg.", "Plateau-Mont-Royal")
        ));
    }

    public static List<SellerOrder> orders() {
        return new ArrayList<>(Arrays.asList(
                new SellerOrder("#NM-003242", "Pending",
                        "Received Nov 3, 2026 at 10:42 AM", "Placed today at 10:42 AM",
                        "Oak side table", "$85.00", "Magnon R.", "MR",
                        "Member since 2012", "Plateau-Mont-Royal",
                        "Exact address shared after confirmation"),
                new SellerOrder("#NM-003243", "In progress",
                        "Received Nov 2, 2026 at 4:12 AM", "Placed Nov 2, 2026 at 4:12 AM",
                        "Lounge chair", "$45.00", "Miguel A.", "MA",
                        "Member since 2019", "Mile End",
                        "Exact address shared after confirmation"),
                new SellerOrder("#NM-003244", "Completed",
                        "Received Nov 2, 2026 at 4:12 AM", "Placed Nov 2, 2026 at 4:12 AM",
                        "Lounge chair", "$45.00", "Miguel A.", "MA",
                        "Member since 2019", "Mile End",
                        "Exact address shared after confirmation"),
                new SellerOrder("#NM-003245", "Cancelled",
                        "Received Nov 2, 2026 at 4:12 AM", "Placed Nov 2, 2026 at 4:12 AM",
                        "Lounge chair", "$45.00", "Miguel A.", "MA",
                        "Member since 2019", "Mile End",
                        "Exact address shared after confirmation")
        ));
    }

    public static int activeListingCount() {
        int count = 0;
        for (Listing listing : listings()) {
            if ("Active".equals(listing.status)) {
                count++;
            }
        }
        return count;
    }

    public static int pendingOrderCount() {
        int count = 0;
        for (SellerOrder order : orders()) {
            if ("Pending".equals(order.status)) {
                count++;
            }
        }
        return count;
    }
}
