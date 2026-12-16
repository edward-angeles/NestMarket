
package com.example.nestmarket.data.repositories;

import com.example.nestmarket.data.models.Listing;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles adding, removing, and retrieving a buyer's cart items.
 * Each buyer has a separate cart collection in Firestore.
 */
public class CartRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public interface CartListCallback {
        void onResult(List<Listing> listings);
        void onError(Exception error);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(Exception error);
    }

    /**
     * Returns the current buyer's cart collection path.
     */
    private String cartPath() {
        if (auth.getCurrentUser() == null) {
            return null;
        }

        return "users/" + auth.getCurrentUser().getUid() + "/cart";
    }

    /**
     * Adds a listing to the buyer's cart.
     */
    public void addToCart(Listing listing, ActionCallback callback) {

        String path = cartPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        if (listing == null || listing.id == null || listing.id.isEmpty()) {
            callback.onError(new Exception("Invalid listing."));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("listingId", listing.id);
        data.put("addedAt", FieldValue.serverTimestamp());

        db.collection(path)
                .document(listing.id)
                .set(data)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    /**
     * Removes a listing from the buyer's cart.
     */
    public void removeFromCart(String listingId, ActionCallback callback) {

        String path = cartPath();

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

    /**
     * Retrieves the buyer's cart listings from Firestore.
     */
    public void getCart(CartListCallback callback) {

        String path = cartPath();

        if (path == null) {
            callback.onError(new Exception("Please log in first."));
            return;
        }

        db.collection(path)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Task<DocumentSnapshot>> tasks = new ArrayList<>();

                    for (DocumentSnapshot cartItem : snapshot.getDocuments()) {

                        String listingId = cartItem.getString("listingId");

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

                                List<Listing> cartListings = new ArrayList<>();

                                for (Object result : results) {

                                    DocumentSnapshot document =
                                            (DocumentSnapshot) result;

                                    if (document.exists()) {

                                        Listing listing = Listing.fromDocument(document);

                                        if ("Active".equals(listing.status)) {
                                            cartListings.add(listing);
                                        }
                                    }
                                }

                                callback.onResult(cartListings);
                            })
                            .addOnFailureListener(callback::onError);
                })
                .addOnFailureListener(callback::onError);
    }
}
