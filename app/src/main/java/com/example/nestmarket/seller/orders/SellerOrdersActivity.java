package com.example.nestmarket.seller.orders;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import java.util.Collections;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.adapters.seller.SellerOrderAdapter;

public class SellerOrdersActivity extends AppCompatActivity implements SellerOrderAdapter.Listener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_orders);
        applyScreenInsets(findViewById(R.id.sellerOrders));

        RecyclerView rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(new SellerOrderAdapter(Collections.emptyList(), this));
        findViewById(R.id.txtEmptyOrders).setVisibility(View.VISIBLE);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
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

    @Override
    public void onOrderClick(SellerOrder order) {
        Intent intent = new Intent(this, OrderDetailsActivity.class);
        order.putInto(intent);
        startActivity(intent);
    }

    @Override
    public void onContactBuyer(SellerOrder order) {
        Toast.makeText(this, "Contact " + order.buyerName, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onMarkReady(SellerOrder order) {
        Toast.makeText(this, order.orderNumber + " marked ready for pickup", Toast.LENGTH_SHORT).show();
    }
}
