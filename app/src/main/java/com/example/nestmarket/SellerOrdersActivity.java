package com.example.nestmarket;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class SellerOrdersActivity extends AppCompatActivity implements SellerOrderAdapter.Listener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_orders);

        RecyclerView rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(new SellerOrderAdapter(SellerSampleData.orders(), this));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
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
