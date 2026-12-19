package com.example.nestmarket.utils;

public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    public static boolean isValid(String phone) {
        return digitCount(phone) >= 10;
    }

    public static int digitCount(String phone) {
        if (phone == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < phone.length(); i++) {
            if (Character.isDigit(phone.charAt(i))) {
                count++;
            }
        }
        return count;
    }
}
