package com.example.nestmarket.data.models;

import android.content.Intent;

public class SellerOrder {

    public static final String EXTRA_ID = "orderId";

    public final String orderId;
    public final String listingId;
    public final String buyerId;
    public final String orderNumber;
    public final String status;
    public final String receivedAt;
    public final String placedAt;
    public final String itemName;
    public final String price;
    public final String buyerName;
    public final String buyerInitials;
    public final String memberSince;
    public final String pickupArea;
    public final String pickupNote;
    public final String imageUrl;
    public final String buyerPhone;
    public final String buyerEmail;

    public SellerOrder(String orderId, String listingId, String buyerId, String orderNumber,
                       String status, String receivedAt, String placedAt, String itemName,
                       String price, String buyerName, String buyerInitials, String memberSince,
                       String pickupArea, String pickupNote, String imageUrl, String buyerPhone,
                       String buyerEmail) {
        this.orderId = empty(orderId);
        this.listingId = empty(listingId);
        this.buyerId = empty(buyerId);
        this.orderNumber = empty(orderNumber);
        this.status = empty(status);
        this.receivedAt = empty(receivedAt);
        this.placedAt = empty(placedAt);
        this.itemName = empty(itemName);
        this.price = empty(price);
        this.buyerName = empty(buyerName);
        this.buyerInitials = empty(buyerInitials);
        this.memberSince = empty(memberSince);
        this.pickupArea = empty(pickupArea);
        this.pickupNote = empty(pickupNote);
        this.imageUrl = empty(imageUrl);
        this.buyerPhone = empty(buyerPhone);
        this.buyerEmail = empty(buyerEmail);
    }

    public void putInto(Intent intent) {
        intent.putExtra(EXTRA_ID, orderId);
        intent.putExtra("listingId", listingId);
        intent.putExtra("buyerId", buyerId);
        intent.putExtra("orderNumber", orderNumber);
        intent.putExtra("status", status);
        intent.putExtra("receivedAt", receivedAt);
        intent.putExtra("placedAt", placedAt);
        intent.putExtra("itemName", itemName);
        intent.putExtra("price", price);
        intent.putExtra("buyerName", buyerName);
        intent.putExtra("buyerInitials", buyerInitials);
        intent.putExtra("memberSince", memberSince);
        intent.putExtra("pickupArea", pickupArea);
        intent.putExtra("pickupNote", pickupNote);
        intent.putExtra("imageUrl", imageUrl);
        intent.putExtra("buyerPhone", buyerPhone);
        intent.putExtra("buyerEmail", buyerEmail);
    }

    public static SellerOrder fromIntent(Intent intent) {
        return new SellerOrder(
                intent.getStringExtra(EXTRA_ID),
                intent.getStringExtra("listingId"),
                intent.getStringExtra("buyerId"),
                intent.getStringExtra("orderNumber"),
                intent.getStringExtra("status"),
                intent.getStringExtra("receivedAt"),
                intent.getStringExtra("placedAt"),
                intent.getStringExtra("itemName"),
                intent.getStringExtra("price"),
                intent.getStringExtra("buyerName"),
                intent.getStringExtra("buyerInitials"),
                intent.getStringExtra("memberSince"),
                intent.getStringExtra("pickupArea"),
                intent.getStringExtra("pickupNote"),
                intent.getStringExtra("imageUrl"),
                intent.getStringExtra("buyerPhone"),
                intent.getStringExtra("buyerEmail"));
    }

    private static String empty(String value) {
        return value == null ? "" : value;
    }
}
