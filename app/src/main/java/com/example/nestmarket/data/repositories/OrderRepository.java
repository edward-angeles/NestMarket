
package com.example.nestmarket.data.repositories;

import com.example.nestmarket.data.models.Order;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles retrieving and updating shared buyer and seller orders.
 * All orders are stored in the top-level Firestore "orders" collection.
 */
public class OrderRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    /**
     * Callback used when a list of orders is retrieved.
     */
    public interface OrdersCallback {
        void onResult(List<Order> orders);
        void onError(Exception error);
    }

    /**
     * Callback used when an order update succeeds or fails.
     */
    public interface ActionCallback {
        void onSuccess();
        void onError(Exception error);
    }

    /**
     * Callback used when a single order is retrieved.
     */
    public interface OrderCallback {
        void onResult(Order order);
        void onError(Exception error);
    }

    /**
     * Retrieves orders belonging to the currently logged-in buyer.
     */
    public void getBuyerOrders(OrdersCallback callback) {

        if (auth.getCurrentUser() == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        String buyerId = auth.getCurrentUser().getUid();

        db.collection("orders")
                .whereEqualTo("buyerId", buyerId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Order> orders = new ArrayList<>();

                    // Convert each Firestore document into an Order object.
                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        orders.add(Order.fromDocument(document));
                    }

                    callback.onResult(orders);
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Retrieves orders belonging to the currently logged-in seller.
     */
    public void getSellerOrders(OrdersCallback callback) {

        if (auth.getCurrentUser() == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        String sellerId = auth.getCurrentUser().getUid();

        db.collection("orders")
                .whereEqualTo("sellerId", sellerId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Order> orders = new ArrayList<>();

                    // Convert each Firestore document into an Order object.
                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        orders.add(Order.fromDocument(document));
                    }

                    Collections.sort(orders, (left, right) ->
                            Long.compare(right.createdAtMillis, left.createdAtMillis));

                    callback.onResult(orders);
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Retrieves one order by its Firestore document ID.
     */
    public void getOrder(String orderId, OrderCallback callback) {

        if (auth.getCurrentUser() == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        if (orderId == null || orderId.trim().isEmpty()) {
            callback.onError(new Exception("Invalid order."));
            return;
        }

        db.collection("orders")
                .document(orderId)
                .get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        callback.onError(new Exception("Order not found."));
                        return;
                    }
                    callback.onResult(Order.fromDocument(document));
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Updates the status of an existing order.
     * Firestore security rules must verify that the current user
     * is authorized to make this change.
     */
    public void updateOrderStatus(
            String orderId,
            String newStatus,
            ActionCallback callback
    ) {

        if (auth.getCurrentUser() == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        if (orderId == null || orderId.trim().isEmpty()) {
            callback.onError(new Exception("Invalid order."));
            return;
        }

        // Only allow recognized order status values.
        if (!Order.STATUS_PENDING.equals(newStatus)
                && !Order.STATUS_CONFIRMED.equals(newStatus)
                && !Order.STATUS_READY.equals(newStatus)
                && !Order.STATUS_COMPLETED.equals(newStatus)
                && !Order.STATUS_CANCELLED.equals(newStatus)) {

            callback.onError(new Exception("Invalid order status."));
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("orders")
                .document(orderId)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }
}
