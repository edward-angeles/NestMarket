package com.example.nestmarket.seller.orders;

import com.example.nestmarket.data.models.Order;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SellerOrderMapperTest {

    @Test
    public void pendingCountIncludesOnlyPendingOrders() {
        List<Order> orders = Arrays.asList(
                order("1", Order.STATUS_PENDING),
                order("2", Order.STATUS_CONFIRMED),
                order("3", Order.STATUS_PENDING),
                order("4", Order.STATUS_CANCELLED)
        );

        assertEquals(2, SellerOrderMapper.pendingCount(orders));
        assertEquals(0, SellerOrderMapper.pendingCount(Collections.emptyList()));
        assertEquals(0, SellerOrderMapper.pendingCount(null));
    }

    @Test
    public void pendingOnlyKeepsPendingOrders() {
        List<Order> orders = Arrays.asList(
                order("1", Order.STATUS_PENDING),
                order("2", Order.STATUS_READY),
                order("3", Order.STATUS_PENDING)
        );

        List<Order> pending = SellerOrderMapper.pendingOnly(orders);

        assertEquals(2, pending.size());
        assertEquals("1", pending.get(0).id);
        assertEquals("3", pending.get(1).id);
    }

    @Test
    public void orderNumberUsesTheEndOfTheDocumentId() {
        assertEquals("#ABC123", SellerOrderMapper.orderNumber("orderABC123"));
        assertEquals("#SHORT", SellerOrderMapper.orderNumber("short"));
        assertEquals("#ORDER", SellerOrderMapper.orderNumber(null));
    }

    @Test
    public void displayPriceAddsADollarSignWhenMissing() {
        assertEquals("$45", SellerOrderMapper.displayPrice("45"));
        assertEquals("$45.00", SellerOrderMapper.displayPrice("$45.00"));
        assertEquals("", SellerOrderMapper.displayPrice(null));
    }

    @Test
    public void pendingOrdersCanBeConfirmedOrDeclined() {
        assertTrue(SellerOrderMapper.canConfirm(Order.STATUS_PENDING));
        assertTrue(SellerOrderMapper.canDecline(Order.STATUS_PENDING));
        assertFalse(SellerOrderMapper.canMarkReady(Order.STATUS_PENDING));
        assertFalse(SellerOrderMapper.canComplete(Order.STATUS_PENDING));
    }

    @Test
    public void confirmedOrdersCanBeMarkedReadyOrDeclined() {
        assertFalse(SellerOrderMapper.canConfirm(Order.STATUS_CONFIRMED));
        assertTrue(SellerOrderMapper.canDecline(Order.STATUS_CONFIRMED));
        assertTrue(SellerOrderMapper.canMarkReady(Order.STATUS_CONFIRMED));
        assertFalse(SellerOrderMapper.canComplete(Order.STATUS_CONFIRMED));
    }

    @Test
    public void readyOrdersCanOnlyBeCompleted() {
        assertFalse(SellerOrderMapper.canConfirm(Order.STATUS_READY));
        assertFalse(SellerOrderMapper.canDecline(Order.STATUS_READY));
        assertFalse(SellerOrderMapper.canMarkReady(Order.STATUS_READY));
        assertTrue(SellerOrderMapper.canComplete(Order.STATUS_READY));
    }

    @Test
    public void listingReturnsToActiveWhenAnOrderIsCancelled() {
        assertEquals("Active", SellerOrderMapper.listingStatusAfter(Order.STATUS_CANCELLED));
        assertEquals("Sold", SellerOrderMapper.listingStatusAfter(Order.STATUS_COMPLETED));
        assertEquals("Pending", SellerOrderMapper.listingStatusAfter(Order.STATUS_CONFIRMED));
        assertEquals("Pending", SellerOrderMapper.listingStatusAfter(Order.STATUS_PENDING));
    }

    @Test
    public void pickupNoteHidesTheExactAddressUntilConfirmation() {
        assertEquals(
                "Exact address shared after confirmation",
                SellerOrderMapper.pickupNote(Order.STATUS_PENDING)
        );
        assertEquals(
                "Share this pickup location with the buyer",
                SellerOrderMapper.pickupNote(Order.STATUS_CONFIRMED)
        );
        assertEquals(
                "Shared after you confirm this order",
                SellerOrderMapper.pickupLocation(Order.STATUS_PENDING, "1610 Rue Sherbrooke")
        );
        assertEquals(
                "1610 Rue Sherbrooke",
                SellerOrderMapper.pickupLocation(Order.STATUS_CONFIRMED, "1610 Rue Sherbrooke")
        );
    }

    private static Order order(String id, String status) {
        return new Order(
                id,
                "buyer",
                "seller",
                "listing",
                "Chair",
                "45",
                status,
                Order.PAYMENT_PAID,
                "Toronto",
                1L
        );
    }
}
