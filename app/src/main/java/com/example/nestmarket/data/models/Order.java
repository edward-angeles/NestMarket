
package com.example.nestmarket.data.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

/**
 * Represents one order shared between a buyer and a seller.
 * Both accounts will read the same order document from Firestore.
 */
public class Order {

    // Order status values used throughout the application.
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_CONFIRMED = "Confirmed";
    public static final String STATUS_READY = "Ready for Pickup";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_CANCELLED = "Cancelled";

    // Payment status values.
    public static final String PAYMENT_PENDING = "Pending";
    public static final String PAYMENT_PAID = "Paid";

    // Firestore document ID.
    public final String id;

    // Firebase user IDs for the buyer and seller.
    public final String buyerId;
    public final String sellerId;

    // Listing information saved when the order is created.
    public final String listingId;
    public final String listingTitle;
    public final String price;

    // Current order and payment states.
    public final String status;
    public final String paymentStatus;

    // Pickup information.
    public final String pickupArea;

    // Order creation time, represented in milliseconds.
    public final long createdAtMillis;

    public Order(
            String id,
            String buyerId,
            String sellerId,
            String listingId,
            String listingTitle,
            String price,
            String status,
            String paymentStatus,
            String pickupArea,
            long createdAtMillis
    ) {
        this.id = id;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.listingId = listingId;
        this.listingTitle = listingTitle;
        this.price = price;
        this.status = status;
        this.paymentStatus = paymentStatus;
        this.pickupArea = pickupArea;
        this.createdAtMillis = createdAtMillis;
    }

    /**
     * Converts a Firestore order document into an Order object.
     */
    public static Order fromDocument(DocumentSnapshot document) {

        long createdAt = 0L;

        Timestamp timestamp = document.getTimestamp("createdAt");

        if (timestamp != null) {
            createdAt = timestamp.toDate().getTime();
        }

        return new Order(
                document.getId(),
                document.getString("buyerId"),
                document.getString("sellerId"),
                document.getString("listingId"),
                document.getString("listingTitle"),
                document.getString("price"),
                document.getString("status"),
                document.getString("paymentStatus"),
                document.getString("pickupArea"),
                createdAt
        );
    }
}
