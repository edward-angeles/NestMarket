package com.example.nestmarket.data.models;

import com.google.firebase.firestore.DocumentSnapshot;

public final class UserProfile {

    public final String userId;
    public final String fullName;
    public final String email;
    public final String phone;
    public final String location;
    public final String photoUrl;
    public final String userType;

    public UserProfile(String userId, String fullName, String email, String phone,
                       String location, String photoUrl, String userType) {
        this.userId = userId;
        this.fullName = fullName == null ? "" : fullName;
        this.email = email == null ? "" : email;
        this.phone = phone == null ? "" : phone;
        this.location = location == null ? "" : location;
        this.photoUrl = photoUrl == null ? "" : photoUrl;
        this.userType = userType == null ? "" : userType;
    }

    private static String firstNonEmpty(String primary, String fallback) {
        if (primary != null && !primary.isEmpty()) {
            return primary;
        }
        return fallback;
    }

    public static UserProfile fromDocument(DocumentSnapshot document) {
        return new UserProfile(
                document.getId(),
                document.getString("fullName"),
                document.getString("email"),
                document.getString("phone"),
                document.getString("location"),
                firstNonEmpty(document.getString("photoUrl"), document.getString("profileImageUrl")),
                document.getString("userType")
        );
    }
}
