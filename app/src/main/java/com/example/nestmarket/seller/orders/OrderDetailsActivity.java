package com.example.nestmarket.seller.orders;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.data.repositories.OrderRepository;
import com.example.nestmarket.seller.listings.ViewListingDetailsActivity;
import com.example.nestmarket.utils.ListingImages;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

public class OrderDetailsActivity extends AppCompatActivity {

    private final SellerOrderLoader loader = new SellerOrderLoader();
    private final OrderRepository orders = new OrderRepository();
    private final ListingRepository listings = new ListingRepository();

    private SellerOrder order;
    private MaterialButton btnConfirm;
    private MaterialButton btnDecline;
    private boolean updating;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_details);
        applyScreenInsets(findViewById(R.id.orderDetails));

        btnConfirm = findViewById(R.id.btnConfirm);
        btnDecline = findViewById(R.id.btnDecline);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvViewListing).setOnClickListener(v -> openListing());
        findViewById(R.id.tvContact).setOnClickListener(v -> contactBuyer());
        findViewById(R.id.tvEditLocation).setVisibility(View.GONE);
        btnConfirm.setOnClickListener(v -> confirmCurrentStep());
        btnDecline.setOnClickListener(v -> confirmDecline());

        String orderId = getIntent().getStringExtra(SellerOrder.EXTRA_ID);
        if (orderId == null || orderId.isEmpty()) {
            order = SellerOrder.fromIntent(getIntent());
            bind(order);
            return;
        }
        loadOrder(orderId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (order != null && !order.orderId.isEmpty() && !updating) {
            loadOrder(order.orderId);
        }
    }

    private void loadOrder(String orderId) {
        loader.loadOrder(orderId, new SellerOrderLoader.OrderCallback() {
            @Override
            public void onResult(SellerOrder result) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                order = result;
                bind(order);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(
                        OrderDetailsActivity.this,
                        error.getMessage() == null ? "Could not load this order." : error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void bind(SellerOrder current) {
        TextView txtOrderNumber = findViewById(R.id.txtOrderNumber);
        TextView txtPlacedAt = findViewById(R.id.txtPlacedAt);
        TextView txtItemName = findViewById(R.id.txtItemName);
        TextView txtItemPrice = findViewById(R.id.txtItemPrice);
        TextView txtBuyerInitials = findViewById(R.id.txtBuyerInitials);
        TextView txtBuyerName = findViewById(R.id.txtBuyerName);
        TextView txtMemberSince = findViewById(R.id.txtMemberSince);
        TextView txtPickupNote = findViewById(R.id.txtPickupNote);
        TextView txtPayout = findViewById(R.id.txtPayout);
        TextView txtPickupLocation = findViewById(R.id.txtPickupLocation);
        ShapeableImageView imgItem = findViewById(R.id.imgItem);

        txtOrderNumber.setText("Order " + current.orderNumber);
        txtPlacedAt.setText(current.placedAt);
        txtItemName.setText(current.itemName);
        txtItemPrice.setText(current.price);
        txtBuyerInitials.setText(current.buyerInitials);
        txtBuyerName.setText(current.buyerName);
        txtMemberSince.setText(current.memberSince);
        txtPickupLocation.setText(SellerOrderMapper.pickupLocation(current.status, current.pickupArea));
        txtPickupNote.setText(current.pickupNote);
        txtPayout.setText(current.price);
        ListingImages.load(imgItem, current.imageUrl);

        highlightStep(current.status);
        bindActions(current.status);
    }

    private void bindActions(String status) {
        if (SellerOrderMapper.canConfirm(status)) {
            btnConfirm.setVisibility(View.VISIBLE);
            btnConfirm.setText("Confirm order");
        } else if (SellerOrderMapper.canMarkReady(status)) {
            btnConfirm.setVisibility(View.VISIBLE);
            btnConfirm.setText("Mark ready for pickup");
        } else if (SellerOrderMapper.canComplete(status)) {
            btnConfirm.setVisibility(View.VISIBLE);
            btnConfirm.setText("Mark completed");
        } else {
            btnConfirm.setVisibility(View.GONE);
        }
        btnDecline.setVisibility(SellerOrderMapper.canDecline(status) ? View.VISIBLE : View.GONE);
        btnConfirm.setEnabled(!updating);
        btnDecline.setEnabled(!updating);
    }

    private void confirmCurrentStep() {
        if (order == null) {
            return;
        }
        if (SellerOrderMapper.canConfirm(order.status)) {
            updateStatus(Order.STATUS_CONFIRMED, "Order confirmed.");
            return;
        }
        if (SellerOrderMapper.canMarkReady(order.status)) {
            updateStatus(Order.STATUS_READY, "Order marked ready for pickup.");
            return;
        }
        if (SellerOrderMapper.canComplete(order.status)) {
            updateStatus(Order.STATUS_COMPLETED, "Order marked completed.");
        }
    }

    private void confirmDecline() {
        if (order == null || !SellerOrderMapper.canDecline(order.status)) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Decline order")
                .setMessage("This will cancel the order and make the listing available again.")
                .setPositiveButton("Decline", (dialog, which) ->
                        updateStatus(Order.STATUS_CANCELLED, "Order declined."))
                .setNegativeButton("Keep order", null)
                .show();
    }

    private void updateStatus(String newStatus, String successMessage) {
        if (updating || order == null) {
            return;
        }
        updating = true;
        bindActions(order.status);
        orders.updateOrderStatus(order.orderId, newStatus, new OrderRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                listings.updateStatus(
                        order.listingId,
                        SellerOrderMapper.listingStatusAfter(newStatus),
                        new ListingRepository.WriteCallback() {
                            @Override
                            public void onSuccess(String listingId) {
                                onStatusSaved(successMessage);
                            }

                            @Override
                            public void onError(Exception error) {
                                onStatusSaved(successMessage);
                            }
                        }
                );
            }

            @Override
            public void onError(Exception error) {
                updating = false;
                if (isFinishing()) {
                    return;
                }
                bindActions(order.status);
                Toast.makeText(
                        OrderDetailsActivity.this,
                        error.getMessage() == null ? "Could not update this order." : error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void onStatusSaved(String successMessage) {
        updating = false;
        if (isFinishing()) {
            return;
        }
        Toast.makeText(this, successMessage, Toast.LENGTH_SHORT).show();
        if (!order.orderId.isEmpty()) {
            loadOrder(order.orderId);
        }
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

    private void openListing() {
        if (order == null || order.listingId.isEmpty()) {
            Toast.makeText(this, "This listing is no longer available.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, ViewListingDetailsActivity.class);
        intent.putExtra(Listing.EXTRA_ID, order.listingId);
        startActivity(intent);
    }

    private void contactBuyer() {
        if (order == null) {
            return;
        }
        if (!order.buyerPhone.isEmpty()) {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + order.buyerPhone)));
            return;
        }
        if (!order.buyerEmail.isEmpty()) {
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + order.buyerEmail));
            startActivity(Intent.createChooser(email, "Contact buyer"));
            return;
        }
        Toast.makeText(this, "No contact details are available for this buyer.", Toast.LENGTH_SHORT).show();
    }

    private void applyScreenInsets(View root) {
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
