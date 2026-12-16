package com.example.nestmarket.seller.orders;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.seller.listings.ViewListingDetailsActivity;

public class OrderDetailsActivity extends AppCompatActivity {

    private TextView txtPickupLocation;
    private SellerOrder order;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_details);

        order = SellerOrder.fromIntent(getIntent());

        TextView txtOrderNumber = findViewById(R.id.txtOrderNumber);
        TextView txtPlacedAt = findViewById(R.id.txtPlacedAt);
        TextView txtItemName = findViewById(R.id.txtItemName);
        TextView txtItemPrice = findViewById(R.id.txtItemPrice);
        TextView txtBuyerInitials = findViewById(R.id.txtBuyerInitials);
        TextView txtBuyerName = findViewById(R.id.txtBuyerName);
        TextView txtMemberSince = findViewById(R.id.txtMemberSince);
        TextView txtPickupNote = findViewById(R.id.txtPickupNote);
        TextView txtPayout = findViewById(R.id.txtPayout);
        txtPickupLocation = findViewById(R.id.txtPickupLocation);

        txtOrderNumber.setText("Order " + order.orderNumber);
        txtPlacedAt.setText(order.placedAt);
        txtItemName.setText(order.itemName);
        txtItemPrice.setText(order.price);
        txtBuyerInitials.setText(order.buyerInitials);
        txtBuyerName.setText(order.buyerName);
        txtMemberSince.setText(order.memberSince);
        txtPickupLocation.setText(order.pickupArea);
        txtPickupNote.setText(order.pickupNote);
        txtPayout.setText(order.price);

        highlightStep(order.status);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvViewListing).setOnClickListener(v ->
                startActivity(new Intent(this, ViewListingDetailsActivity.class)));
        findViewById(R.id.tvContact).setOnClickListener(v ->
                Toast.makeText(this, "Contact " + order.buyerName, Toast.LENGTH_SHORT).show());
        findViewById(R.id.tvEditLocation).setOnClickListener(v -> editLocation());
        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            Toast.makeText(this, "Order confirmed.", Toast.LENGTH_SHORT).show();
            finish();
        });
        findViewById(R.id.btnDecline).setOnClickListener(v -> {
            Toast.makeText(this, "Order declined.", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void highlightStep(String status) {
        TextView received = findViewById(R.id.txtStepReceived);
        TextView confirmed = findViewById(R.id.txtStepConfirmed);
        TextView pickedUp = findViewById(R.id.txtStepPickedUp);
        styleStep(received, false);
        styleStep(confirmed, false);
        styleStep(pickedUp, false);
        if ("Completed".equals(status)) {
            styleStep(pickedUp, true);
        } else if ("In progress".equals(status)) {
            styleStep(confirmed, true);
        } else if (!"Cancelled".equals(status)) {
            styleStep(received, true);
        }
    }

    private void styleStep(TextView step, boolean active) {
        step.setTextColor(getColor(active ? R.color.primary_green : R.color.secondary_text));
        step.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void editLocation() {
        EditText input = new EditText(this);
        input.setText(txtPickupLocation.getText());
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Pickup location")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (!TextUtils.isEmpty(value)) {
                        txtPickupLocation.setText(value);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
