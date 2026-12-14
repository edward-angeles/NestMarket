package com.example.nestmarket;

public class Listing {

    public final String title;
    public final String price;
    public final String status;
    public final String category;
    public final String condition;
    public final String description;
    public final String pickupArea;

    public Listing(String title, String price, String status, String category,
                   String condition, String description, String pickupArea) {
        this.title = title;
        this.price = price;
        this.status = status;
        this.category = category;
        this.condition = condition;
        this.description = description;
        this.pickupArea = pickupArea;
    }
}
