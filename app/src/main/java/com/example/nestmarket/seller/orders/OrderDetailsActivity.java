
package com.example.nestmarket.seller.orders;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.seller.listings.ViewListingDetailsActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class OrderDetailsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private SellerOrder order;
    private String orderId;
    private String listingId;
    private String buyerId;

    private TextView txtPickupLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_details);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        order = SellerOrder.fromIntent(getIntent());

        orderId = getIntent().getStringExtra("orderId");
        listingId = getIntent().getStringExtra("listingId");

        txtPickupLocation = findViewById(R.id.txtPickupLocation);

        displayOrder();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.tvViewListing).setOnClickListener(v -> viewListing());

        findViewById(R.id.tvContact).setOnClickListener(v -> contactBuyer());

        findViewById(R.id.tvEditLocation).setOnClickListener(v -> editLocation());

        findViewById(R.id.btnConfirm).setOnClickListener(v ->
                updateStatus(Order.STATUS_CONFIRMED));

        findViewById(R.id.btnDecline).setOnClickListener(v ->
                updateStatus(Order.STATUS_CANCELLED));

        loadOrder();
    }

    private void displayOrder() {
        ((TextView) findViewById(R.id.txtOrderNumber))
                .setText("Order " + order.orderNumber);

        ((TextView) findViewById(R.id.txtPlacedAt))
                .setText(order.placedAt);

        ((TextView) findViewById(R.id.txtItemName))
                .setText(order.itemName);

        ((TextView) findViewById(R.id.txtItemPrice))
                .setText(order.price);

        ((TextView) findViewById(R.id.txtBuyerInitials))
                .setText(order.buyerInitials);

        ((TextView) findViewById(R.id.txtBuyerName))
                .setText(order.buyerName);

        ((TextView) findViewById(R.id.txtMemberSince))
                .setText(order.memberSince);

        txtPickupLocation.setText(order.pickupArea);

        ((TextView) findViewById(R.id.txtPickupNote))
                .setText(order.pickupNote);

        ((TextView) findViewById(R.id.txtPayout))
                .setText(order.price);

        highlightStep(order.status);
    }

    private void loadOrder() {
        if (TextUtils.isEmpty(orderId)) {
            Toast.makeText(this,
                    "Order ID is missing. Please reopen this order.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        db.collection("orders").document(orderId).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        Toast.makeText(this, "Order not found.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String sellerId = document.getString("sellerId");

                    if (auth.getCurrentUser() == null ||
                            !auth.getCurrentUser().getUid().equals(sellerId)) {
                        Toast.makeText(this, "You cannot access this order.",
                                Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    listingId = document.getString("listingId");
                    buyerId = document.getString("buyerId");

                    String pickupArea = document.getString("pickupArea");
                    if (pickupArea != null) {
                        txtPickupLocation.setText(pickupArea);
                    }

                    String status = document.getString("status");
                    if (status != null) {
                        highlightStep(status);
                        updateButtons(status);
                    }
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Could not load order: "
                                + error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void updateStatus(String newStatus) {
        if (TextUtils.isEmpty(orderId)) {
            Toast.makeText(this, "Order ID is missing.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("orders").document(orderId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Order status updated to " + newStatus,
                            Toast.LENGTH_SHORT).show();

                    highlightStep(newStatus);
                    updateButtons(newStatus);
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this,
                                "Could not update order: " + error.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void updateButtons(String status) {
        findViewById(R.id.btnConfirm).setEnabled(
                Order.STATUS_PENDING.equals(status));

        findViewById(R.id.btnDecline).setEnabled(
                Order.STATUS_PENDING.equals(status)
                        || Order.STATUS_CONFIRMED.equals(status));
    }

    private void viewListing() {
        if (TextUtils.isEmpty(listingId)) {
            Toast.makeText(this, "Listing information unavailable.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, ViewListingDetailsActivity.class);
        intent.putExtra(Listing.EXTRA_ID, listingId);
        startActivity(intent);
    }

    private void contactBuyer() {
        if (TextUtils.isEmpty(buyerId)) {
            Toast.makeText(this, "Buyer information unavailable.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users").document(buyerId).get()
                .addOnSuccessListener(document -> {
                    String email = document.getString("email");

                    if (TextUtils.isEmpty(email)) {
                        Toast.makeText(this, "Buyer email unavailable.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
                    emailIntent.setData(Uri.parse("mailto:" + Uri.encode(email)));
                    emailIntent.putExtra(Intent.EXTRA_SUBJECT,
                            "About your NestMarket order");

                    startActivity(Intent.createChooser(emailIntent,
                            "Contact buyer"));
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, "Could not load buyer information.",
                                Toast.LENGTH_SHORT).show());
    }

    private void editLocation() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(txtPickupLocation.getText());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("Pickup location")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String value = input.getText().toString().trim();

                    if (TextUtils.isEmpty(value)) {
                        Toast.makeText(this, "Enter a pickup location.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (TextUtils.isEmpty(orderId)) {
                        Toast.makeText(this, "Order ID is missing.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> updates = new HashMap<>();
                    updates.put("pickupArea", value);
                    updates.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("orders").document(orderId)
                            .update(updates)
                            .addOnSuccessListener(unused -> {
                                txtPickupLocation.setText(value);
                                Toast.makeText(this,
                                        "Pickup location saved.",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(error ->
                                    Toast.makeText(this,
                                            "Could not save location: "
                                                    + error.getMessage(),
                                            Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void highlightStep(String status) {
        TextView received = findViewById(R.id.txtStepReceived);
        TextView confirmed = findViewById(R.id.txtStepConfirmed);
        TextView pickedUp = findViewById(R.id.txtStepPickedUp);

        styleStep(received, false);
        styleStep(confirmed, false);
        styleStep(pickedUp, false);

        if (Order.STATUS_COMPLETED.equals(status)) {
            styleStep(pickedUp, true);
            styleStep(confirmed, true);
            styleStep(received, true);
        } else if (Order.STATUS_READY.equals(status)) {
            styleStep(pickedUp, true);
            styleStep(confirmed, true);
            styleStep(received, true);
        } else if (Order.STATUS_CONFIRMED.equals(status)) {
            styleStep(confirmed, true);
            styleStep(received, true);
        } else if (Order.STATUS_PENDING.equals(status)) {
            styleStep(received, true);
        }
    }

    private void styleStep(TextView step, boolean active) {
        step.setTextColor(getColor(
                active ? R.color.primary_green : R.color.secondary_text));

        step.setTypeface(null, active
                ? android.graphics.Typeface.BOLD
                : android.graphics.Typeface.NORMAL);
    }
}
