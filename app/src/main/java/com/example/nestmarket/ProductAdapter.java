package com.example.nestmarket;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Holder> {

    public interface Listener {
        void onProductClick(Listing listing);
    }

    private final List<Listing> listings = new ArrayList<>();
    private final Listener listener;

    public ProductAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Listing> next) {
        listings.clear();
        listings.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Listing listing = listings.get(position);
        holder.txtProductName.setText(listing.title);
        holder.txtProductPrice.setText(listing.displayPrice());
        holder.txtProductLocation.setText(listing.pickupArea);
        ListingImages.load(holder.imgProduct, listing.firstImageUrl());
        holder.itemView.setOnClickListener(v -> listener.onProductClick(listing));
    }

    @Override
    public int getItemCount() {
        return listings.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView imgProduct;
        final TextView txtProductName;
        final TextView txtProductPrice;
        final TextView txtProductLocation;

        Holder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.imgProduct);
            txtProductName = itemView.findViewById(R.id.txtProductName);
            txtProductPrice = itemView.findViewById(R.id.txtProductPrice);
            txtProductLocation = itemView.findViewById(R.id.txtProductLocation);
        }
    }
}
