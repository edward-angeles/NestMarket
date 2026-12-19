package com.example.nestmarket.data.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Listing {

    public static final String EXTRA_ID = "listingId";

    public final String id;
    public final String sellerId;
    public final String title;
    public final String price;
    public final String status;
    public final String category;
    public final String condition;
    public final String description;
    public final String pickupArea;
    public final Double pickupLat;
    public final Double pickupLng;
    public final String pickupPlaceId;
    public final List<String> imageUrls;
    public final long createdAtMillis;

    // Temporary checkout reservation information.
    public final String reservationBuyerId;
    public final long reservationExpiresAtMillis;

    public Listing(String title, String price, String status, String category,
                   String condition, String description, String pickupArea) {
        this(null, null, title, price, status, category, condition,
                description, pickupArea, null, null, null, Collections.emptyList(),
                0L, null, 0L);
    }

    public Listing(String id, String sellerId, String title, String price,
                   String status, String category, String condition,
                   String description, String pickupArea,
                   List<String> imageUrls, long createdAtMillis,
                   String reservationBuyerId,
                   long reservationExpiresAtMillis) {
        this(id, sellerId, title, price, status, category, condition,
                description, pickupArea, null, null, null, imageUrls,
                createdAtMillis, reservationBuyerId, reservationExpiresAtMillis);
    }

    public Listing(String id, String sellerId, String title, String price,
                   String status, String category, String condition,
                   String description, String pickupArea,
                   Double pickupLat, Double pickupLng, String pickupPlaceId,
                   List<String> imageUrls, long createdAtMillis,
                   String reservationBuyerId,
                   long reservationExpiresAtMillis) {

        this.id = id;
        this.sellerId = sellerId;
        this.title = title == null ? "" : title;
        this.price = price == null ? "" : price;
        this.status = status == null ? "" : status;
        this.category = category == null ? "" : category;
        this.condition = condition == null ? "" : condition;
        this.description = description == null ? "" : description;
        this.pickupArea = pickupArea == null ? "" : pickupArea;
        this.pickupLat = pickupLat;
        this.pickupLng = pickupLng;
        this.pickupPlaceId = pickupPlaceId == null ? "" : pickupPlaceId;
        this.imageUrls = imageUrls == null
                ? Collections.emptyList() : imageUrls;
        this.createdAtMillis = createdAtMillis;

        this.reservationBuyerId = reservationBuyerId;
        this.reservationExpiresAtMillis = reservationExpiresAtMillis;
    }

    public static Listing fromDocument(DocumentSnapshot document) {

        long createdAt = 0L;
        Timestamp createdTimestamp = document.getTimestamp("createdAt");

        if (createdTimestamp != null) {
            createdAt = createdTimestamp.toDate().getTime();
        }

        long reservationExpiry = 0L;
        Timestamp expiryTimestamp =
                document.getTimestamp("reservationExpiresAt");

        if (expiryTimestamp != null) {
            reservationExpiry = expiryTimestamp.toDate().getTime();
        }

        return new Listing(
                document.getId(),
                document.getString("sellerId"),
                document.getString("title"),
                document.getString("price"),
                document.getString("status"),
                document.getString("category"),
                document.getString("condition"),
                document.getString("description"),
                document.getString("pickupArea"),
                number(document.get("pickupLat")),
                number(document.get("pickupLng")),
                document.getString("pickupPlaceId"),
                stringList(document.get("imageUrls")),
                createdAt,
                document.getString("reservationBuyerId"),
                reservationExpiry
        );
    }

    // Returns whether another buyer currently holds this reservation.
    public boolean hasActiveReservation() {
        return reservationBuyerId != null
                && !reservationBuyerId.isEmpty()
                && reservationExpiresAtMillis > System.currentTimeMillis();
    }

    public boolean hasPickupCoordinates() {
        return pickupLat != null && pickupLng != null;
    }

    public String displayPrice() {
        if (price.isEmpty() || price.startsWith("$")) {
            return price;
        }
        return "$" + price;
    }

    public String firstImageUrl() {
        return imageUrls.isEmpty() ? "" : imageUrls.get(0);
    }

    static Double number(Object raw) {
        if (raw instanceof Number) {
            return ((Number) raw).doubleValue();
        }
        return null;
    }

    private static List<String> stringList(Object raw) {
        List<String> urls = new ArrayList<>();

        if (!(raw instanceof List)) {
            return urls;
        }

        for (Object item : (List<?>) raw) {
            if (item != null) {
                urls.add(String.valueOf(item));
            }
        }

        return urls;
    }
}
