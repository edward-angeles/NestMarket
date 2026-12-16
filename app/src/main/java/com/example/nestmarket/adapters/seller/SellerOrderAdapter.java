package com.example.nestmarket.adapters.seller;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.SellerOrder;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class SellerOrderAdapter extends RecyclerView.Adapter<SellerOrderAdapter.Holder> {

    public interface Listener {
        void onOrderClick(SellerOrder order);

        void onContactBuyer(SellerOrder order);

        void onMarkReady(SellerOrder order);
    }

    private final List<SellerOrder> orders;
    private final Listener listener;

    public SellerOrderAdapter(List<SellerOrder> orders, Listener listener) {
        this.orders = orders;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seller_order, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        SellerOrder order = orders.get(position);
        holder.txtOrderNumber.setText(order.orderNumber);
        holder.txtStatus.setText(order.status);
        holder.txtStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), statusColor(order.status))));
        holder.txtReceived.setText(order.receivedAt);
        holder.txtItemName.setText(order.itemName);
        holder.txtPrice.setText(order.price);
        holder.txtBuyer.setText("Buyer: " + order.buyerName);
        holder.divider.setVisibility(position == orders.size() - 1 ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
        holder.btnContact.setOnClickListener(v -> listener.onContactBuyer(order));
        holder.btnReady.setOnClickListener(v -> listener.onMarkReady(order));
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    private int statusColor(String status) {
        if ("Pending".equals(status) || "New".equals(status)) {
            return R.color.status_active;
        }
        if ("In progress".equals(status)) {
            return R.color.accent_green;
        }
        if ("Cancelled".equals(status)) {
            return R.color.status_cancelled;
        }
        return R.color.status_sold;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView txtOrderNumber;
        final TextView txtStatus;
        final TextView txtReceived;
        final TextView txtItemName;
        final TextView txtPrice;
        final TextView txtBuyer;
        final MaterialButton btnContact;
        final MaterialButton btnReady;
        final View divider;

        Holder(@NonNull View itemView) {
            super(itemView);
            txtOrderNumber = itemView.findViewById(R.id.txtOrderNumber);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            txtReceived = itemView.findViewById(R.id.txtReceived);
            txtItemName = itemView.findViewById(R.id.txtItemName);
            txtPrice = itemView.findViewById(R.id.txtPrice);
            txtBuyer = itemView.findViewById(R.id.txtBuyer);
            btnContact = itemView.findViewById(R.id.btnContact);
            btnReady = itemView.findViewById(R.id.btnReady);
            divider = itemView.findViewById(R.id.divider);
        }
    }
}
