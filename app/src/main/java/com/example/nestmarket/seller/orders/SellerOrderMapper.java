package com.example.nestmarket.seller.orders;

import com.example.nestmarket.data.models.Order;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure helpers for seller order counts, labels, and allowed status changes.
 */
public final class SellerOrderMapper {

    private SellerOrderMapper() {
    }

    public static int pendingCount(List<Order> orders) {
        return pendingOnly(orders).size();
    }

    public static List<Order> pendingOnly(List<Order> orders) {
        List<Order> pending = new ArrayList<>();
        if (orders == null) {
            return pending;
        }
        for (Order order : orders) {
            if (order != null && Order.STATUS_PENDING.equals(order.status)) {
                pending.add(order);
            }
        }
        return pending;
    }

    public static String orderNumber(String orderId) {
        if (orderId == null || orderId.trim().isEmpty()) {
            return "#ORDER";
        }
        String trimmed = orderId.trim();
        String suffix = trimmed.length() <= 6
                ? trimmed
                : trimmed.substring(trimmed.length() - 6);
        return "#" + suffix.toUpperCase(Locale.US);
    }

    public static String displayPrice(String price) {
        if (price == null || price.trim().isEmpty()) {
            return "";
        }
        String trimmed = price.trim();
        return trimmed.startsWith("$") ? trimmed : "$" + trimmed;
    }

    public static boolean canConfirm(String status) {
        return Order.STATUS_PENDING.equals(status);
    }

    public static boolean canDecline(String status) {
        return Order.STATUS_PENDING.equals(status)
                || Order.STATUS_CONFIRMED.equals(status);
    }

    public static boolean canMarkReady(String status) {
        return Order.STATUS_CONFIRMED.equals(status);
    }

    public static boolean canComplete(String status) {
        return Order.STATUS_READY.equals(status);
    }

    public static String listingStatusAfter(String orderStatus) {
        if (Order.STATUS_CANCELLED.equals(orderStatus)) {
            return "Active";
        }
        if (Order.STATUS_COMPLETED.equals(orderStatus)) {
            return "Sold";
        }
        return "Pending";
    }

    public static String pickupLocation(String status, String pickupArea) {
        if (Order.STATUS_PENDING.equals(status) || status == null || status.isEmpty()) {
            return "Shared after you confirm this order";
        }
        return pickupArea == null ? "" : pickupArea;
    }

    public static String pickupNote(String status) {
        if (Order.STATUS_PENDING.equals(status) || status == null || status.isEmpty()) {
            return "Exact address shared after confirmation";
        }
        if (Order.STATUS_CANCELLED.equals(status)) {
            return "This order was cancelled";
        }
        if (Order.STATUS_COMPLETED.equals(status)) {
            return "Pickup completed";
        }
        return "Share this pickup location with the buyer";
    }

    public static String receivedLabel(long createdAtMillis) {
        if (createdAtMillis <= 0L) {
            return "Received recently";
        }
        return "Received " + formatWhen(createdAtMillis);
    }

    public static String placedLabel(long createdAtMillis) {
        if (createdAtMillis <= 0L) {
            return "Placed recently";
        }
        return "Placed " + formatWhen(createdAtMillis);
    }

    private static String formatWhen(long createdAtMillis) {
        Date date = new Date(createdAtMillis);
        SimpleDateFormat time = new SimpleDateFormat("h:mm a", Locale.getDefault());
        if (isToday(createdAtMillis)) {
            return "today at " + time.format(date);
        }
        SimpleDateFormat day = new SimpleDateFormat("MMM d 'at' h:mm a", Locale.getDefault());
        return day.format(date);
    }

    private static boolean isToday(long createdAtMillis) {
        Calendar created = Calendar.getInstance();
        created.setTimeInMillis(createdAtMillis);
        Calendar today = Calendar.getInstance();
        return created.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && created.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR);
    }
}
