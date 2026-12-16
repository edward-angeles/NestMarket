
package com.example.nestmarket.data.repositories;

import com.example.nestmarket.data.models.Listing;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles adding, removing, and checking a buyer's favorite listings.
 * Each buyer has a separate favorites collection in Firestore.
 */
public class FavoritesRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public interface FavoriteCallback {
        void onResult(boolean isFavorite);
        void onError(Exception error);
    }

    public interface FavoritesListCallback {
        void onResult(List<Listing> listings);
        void onError(Exception error);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(Exception error);
    }

    /**
     * Returns the current buyer's favorites collection path.
     */
    private String favoritesPath() {
        if (auth.getCurrentUser() == null) {
            return null;
        }

        return "users/" + auth.getCurrentUser().getUid() + "/favorites";
    }

    /**
     * Checks whether a listing is already saved.
     */
    public void isFavorite(String listingId, FavoriteCallback callback) {
        String path = favoritesPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        db.collection(path)
                .document(listingId)
                .get()
                .addOnSuccessListener(document ->
                        callback.onResult(document.exists()))
                .addOnFailureListener(callback::onError);
    }

    /**
     * Retrieves all listings saved by the current buyer.
     */
    public void getFavorites(FavoritesListCallback callback) {

        String path = favoritesPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        db.collection(path)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Task<DocumentSnapshot>> tasks = new ArrayList<>();

                    for (DocumentSnapshot favorite : snapshot.getDocuments()) {

                        String listingId = favorite.getString("listingId");

                        if (listingId != null) {
                            tasks.add(
                                    db.collection("listings")
                                            .document(listingId)
                                            .get()
                            );
                        }
                    }

                    Tasks.whenAllSuccess(tasks)
                            .addOnSuccessListener(results -> {

                                List<Listing> savedListings = new ArrayList<>();

                                for (Object result : results) {

                                    DocumentSnapshot document =
                                            (DocumentSnapshot) result;

                                    if (document.exists()) {
                                        Listing listing = Listing.fromDocument(document);

                                        if ("Active".equals(listing.status)) {
                                            savedListings.add(listing);
                                        }
                                    }
                                }

                                callback.onResult(savedListings);
                            })
                            .addOnFailureListener(callback::onError);
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Saves a listing to the buyer's favorites.
     */
    public void addFavorite(Listing listing, ActionCallback callback) {
        String path = favoritesPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("listingId", listing.id);
        data.put("savedAt", FieldValue.serverTimestamp());

        db.collection(path)
                .document(listing.id)
                .set(data)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    /**
     * Removes a listing from the buyer's favorites.
     */
    public void removeFavorite(String listingId, ActionCallback callback) {
        String path = favoritesPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        db.collection(path)
                .document(listingId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }
}
