
package com.example.nestmarket.buyer.favorites;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.adapters.ProductAdapter;
import com.example.nestmarket.buyer.products.ProductDetailActivity;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.FavoritesRepository;

public class BuyerFavoritesActivity extends AppCompatActivity {

    private final FavoritesRepository favorites = new FavoritesRepository();

    private ProductAdapter productAdapter;
    private TextView txtFavoritesCount;
    private View layoutEmptyFavorites;
    private RecyclerView rvFavorites;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_favorites);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        txtFavoritesCount = findViewById(R.id.txtFavoritesCount);
        layoutEmptyFavorites = findViewById(R.id.layoutEmptyFavorites);
        rvFavorites = findViewById(R.id.rvFavorites);
// Reload favorites when returning from Product Details.
        rvFavorites.setLayoutManager(new GridLayoutManager(this, 2));

        productAdapter = new ProductAdapter(new ProductAdapter.Listener() {

            @Override
            public void onProductClick(Listing listing) {
                Intent intent = new Intent(
                        BuyerFavoritesActivity.this,
                        ProductDetailActivity.class
                );
                intent.putExtra(Listing.EXTRA_ID, listing.id);
                startActivity(intent);
            }

            @Override
            public void onFavoriteRemoved(Listing listing) {
                // Reload the list after a favorite is removed.
                loadFavorites();
            }
        });
        rvFavorites.setAdapter(productAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFavorites();
    }

    /**
     * Loads the current buyer's saved listings.
     */
    private void loadFavorites() {

        favorites.getFavorites(new FavoritesRepository.FavoritesListCallback() {

            @Override
            public void onResult(java.util.List<Listing> listings) {

                if (isFinishing()) {
                    return;
                }

                productAdapter.submit(listings);

                txtFavoritesCount.setText(
                        "Your saved items (" + listings.size() + ")"
                );

                boolean isEmpty = listings.isEmpty();

                layoutEmptyFavorites.setVisibility(
                        isEmpty ? View.VISIBLE : View.GONE
                );

                rvFavorites.setVisibility(
                        isEmpty ? View.GONE : View.VISIBLE
                );
            }

            @Override
            public void onError(Exception error) {

                if (isFinishing()) {
                    return;
                }

                Toast.makeText(
                        BuyerFavoritesActivity.this,
                        "Could not load favorites: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
