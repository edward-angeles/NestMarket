package com.example.nestmarket.utils;

public final class ProfileInitials {

    private ProfileInitials() {
    }

    public static String fromName(String fullName) {
        if (fullName == null) {
            return "?";
        }
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        String[] parts = trimmed.split("\\s+");
        String first = firstLetter(parts[0]);
        if (parts.length == 1) {
            return first;
        }
        return first + firstLetter(parts[parts.length - 1]);
    }

    public static String firstName(String fullName) {
        if (fullName == null) {
            return "";
        }
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.split("\\s+")[0];
    }

    private static String firstLetter(String value) {
        if (value == null || value.isEmpty()) {
            return "?";
        }
        return value.substring(0, 1).toUpperCase();
    }
}
