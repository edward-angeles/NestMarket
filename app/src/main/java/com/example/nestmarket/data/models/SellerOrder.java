package com.example.nestmarket.data.models;

import android.content.Intent;

import com.example.nestmarket.data.sample.SellerSampleData;

public class SellerOrder {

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

    public SellerOrder(String orderNumber, String status, String receivedAt, String placedAt,
                       String itemName, String price, String buyerName, String buyerInitials,
                       String memberSince, String pickupArea, String pickupNote) {
        this.orderNumber = orderNumber;
        this.status = status;
        this.receivedAt = receivedAt;
        this.placedAt = placedAt;
        this.itemName = itemName;
        this.price = price;
        this.buyerName = buyerName;
        this.buyerInitials = buyerInitials;
        this.memberSince = memberSince;
        this.pickupArea = pickupArea;
        this.pickupNote = pickupNote;
    }

    public void putInto(Intent intent) {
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
    }

    public static SellerOrder fromIntent(Intent intent) {
        if (intent == null || intent.getStringExtra("orderNumber") == null) {
            return SellerSampleData.orders().get(0);
        }
        return new SellerOrder(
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
                intent.getStringExtra("pickupNote"));
    }
}
