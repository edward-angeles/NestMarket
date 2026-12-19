
package com.example.nestmarket.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.FavoritesRepository;
import com.example.nestmarket.utils.ListingImages;

import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Holder> {

    public interface Listener {
        void onProductClick(Listing listing);

        // Optional callback when a favorite is removed.
        default void onFavoriteRemoved(Listing listing) {
        }
    }

    private final List<Listing> listings = new ArrayList<>();
    private final Listener listener;
    private final FavoritesRepository favoritesRepository =
            new FavoritesRepository();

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

        // Open the product detail screen.
        holder.itemView.setOnClickListener(v ->
                listener.onProductClick(listing));

        // Check whether this product is already in Favorites.
        holder.isFavorite = false;
        holder.btnFavorite.setImageResource(R.drawable.ic_favorite);

        favoritesRepository.isFavorite(listing.id,
                new FavoritesRepository.FavoriteCallback() {
                    @Override
                    public void onResult(boolean isFavorite) {
                        // Make sure this holder still represents this listing.
                        if (!listing.id.equals(holder.boundListingId)) return;

                        holder.isFavorite = isFavorite;
                        holder.btnFavorite.setImageResource(
                                isFavorite
                                        ? R.drawable.ic_favorite_filled
                                        : R.drawable.ic_favorite
                        );
                    }

                    @Override
                    public void onError(Exception error) {
                        // Keep the default unfilled icon if the check fails.
                    }
                });

        // Add or remove the product from Favorites.
        holder.btnFavorite.setOnClickListener(v -> {
            holder.btnFavorite.setEnabled(false);

            FavoritesRepository.ActionCallback callback =
                    new FavoritesRepository.ActionCallback() {
                        @Override
                        public void onSuccess() {
                            holder.isFavorite = !holder.isFavorite;

                            // Notify the screen when a listing is removed from Favorites.
                            if (!holder.isFavorite) {
                                listener.onFavoriteRemoved(listing);
                            }

                            holder.btnFavorite.setImageResource(
                                    holder.isFavorite
                                            ? R.drawable.ic_favorite_filled
                                            : R.drawable.ic_favorite
                            );

                            Toast.makeText(
                                    holder.itemView.getContext(),
                                    holder.isFavorite
                                            ? "Added to Favorites"
                                            : "Removed from Favorites",
                                    Toast.LENGTH_SHORT
                            ).show();

                            holder.btnFavorite.setEnabled(true);
                        }

                        @Override
                        public void onError(Exception error) {
                            Toast.makeText(
                                    holder.itemView.getContext(),
                                    "Could not update Favorites: "
                                            + error.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();

                            holder.btnFavorite.setEnabled(true);
                        }
                    };

            if (holder.isFavorite) {
                favoritesRepository.removeFavorite(listing.id, callback);
            } else {
                favoritesRepository.addFavorite(listing, callback);
            }
        });

        holder.boundListingId = listing.id;
    }

    @Override
    public int getItemCount() {
        return listings.size();
    }

    static class Holder extends RecyclerView.ViewHolder {

        final ImageView imgProduct;
        final ImageView btnFavorite;
        final TextView txtProductName;
        final TextView txtProductPrice;
        final TextView txtProductLocation;

        boolean isFavorite = false;
        String boundListingId;

        Holder(@NonNull View itemView) {
            super(itemView);

            imgProduct = itemView.findViewById(R.id.imgProduct);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
            txtProductName = itemView.findViewById(R.id.txtProductName);
            txtProductPrice = itemView.findViewById(R.id.txtProductPrice);
            txtProductLocation = itemView.findViewById(R.id.txtProductLocation);
        }
    }
}
