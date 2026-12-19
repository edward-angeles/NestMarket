package com.example.nestmarket.data.models;

public class PickupLocation {

    public final String address;
    public final double latitude;
    public final double longitude;
    public final String placeId;

    public PickupLocation(String address, double latitude, double longitude, String placeId) {
        this.address = address == null ? "" : address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.placeId = placeId == null ? "" : placeId;
    }

    public boolean isComplete() {
        return !address.trim().isEmpty();
    }
}
