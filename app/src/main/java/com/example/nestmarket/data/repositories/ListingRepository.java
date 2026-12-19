package com.example.nestmarket.data.repositories;

import android.net.Uri;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.seller.listings.ListingFilters;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.firebase.FirebaseApp;
public final class ListingRepository {

    public interface ListingsCallback {
        void onResult(List<Listing> listings);

        void onError(Exception error);
    }

    public interface ListingCallback {
        void onResult(Listing listing);

        void onError(Exception error);
    }

    public interface WriteCallback {
        void onSuccess(String listingId);

        void onError(Exception error);
    }

    public interface NameCallback {
        void onResult(String name);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseStorage storage = FirebaseStorage.getInstance();

    public void create(String sellerId, String title, String price, String category,
                       String condition, String description, String pickupArea,
                       Double pickupLat, Double pickupLng, String pickupPlaceId,
                       List<Uri> photos, WriteCallback callback) {
        String listingId = db.collection("listings").document().getId();
        upload(sellerId, listingId, photos, urls -> write(
                listingId, sellerId, title, price, "Active", category, condition,
                description, pickupArea, pickupLat, pickupLng, pickupPlaceId,
                urls, true, callback
        ), callback);


    }

    public void update(String listingId, String sellerId, String title, String price,
                       String status, String category, String condition, String description,
                       String pickupArea, Double pickupLat, Double pickupLng, String pickupPlaceId,
                       List<String> existingUrls, List<Uri> newPhotos,
                       WriteCallback callback) {
        String storedStatus = "Available".equals(status) ? "Active" : status;
        if (newPhotos == null || newPhotos.isEmpty()) {
            write(listingId, sellerId, title, price, storedStatus, category, condition,
                    description, pickupArea, pickupLat, pickupLng, pickupPlaceId,
                    existingUrls, false, callback);
            return;
        }
        upload(sellerId, listingId, newPhotos, urls -> write(
                listingId, sellerId, title, price, storedStatus, category, condition,
                description, pickupArea, pickupLat, pickupLng, pickupPlaceId,
                urls, false, callback
        ), callback);
    }

    public void listingsForSeller(String sellerId, ListingsCallback callback) {
        db.collection("listings")
                .whereEqualTo("sellerId", sellerId)
                .get()
                .addOnSuccessListener(snapshot -> callback.onResult(sorted(snapshot.getDocuments())))
                .addOnFailureListener(callback::onError);
    }

//    public void activeListings(ListingsCallback callback) {
//        db.collection("listings")
//                .whereEqualTo("status", "Active")
//                .get()
//                .addOnSuccessListener(snapshot -> callback.onResult(sorted(snapshot.getDocuments())))
//                .addOnFailureListener(callback::onError);
//    }

    public void testKnownListing() {
        String listingId = "RZ6iuICSoXVDFOTkb0tg";

        db.collection("listings")
                .document(listingId).get(
                        com.google.firebase.firestore.Source.SERVER
                )
                .addOnSuccessListener(document -> {
                    android.util.Log.d("LISTING_DEBUG",
                            "Project: " + db.getApp().getOptions().getProjectId());

                    android.util.Log.d("LISTING_DEBUG",
                            "Project number: " +
                                    db.getApp().getOptions().getGcmSenderId());

                    android.util.Log.d("LISTING_DEBUG",
                            "Document path: " + document.getReference().getPath());

                    android.util.Log.d("LISTING_DEBUG",
                            "Document exists: " + document.exists());

                    android.util.Log.d("LISTING_DEBUG",
                            "Document data: " + document.getData());
                })
                .addOnFailureListener(error ->
                        android.util.Log.e("LISTING_DEBUG",
                                "Direct document read failed", error));
    }


    public void activeListings(ListingsCallback callback) {

        // Retrieve listings that are marked as Active.
        db.collection("listings")
                .whereEqualTo("status", "Active")
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Listing> availableListings = new ArrayList<>();

                    String currentBuyerId =
                            com.google.firebase.auth.FirebaseAuth
                                    .getInstance()
                                    .getCurrentUser() == null
                                    ? null
                                    : com.google.firebase.auth.FirebaseAuth
                                    .getInstance()
                                    .getCurrentUser()
                                    .getUid();

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        Listing listing = Listing.fromDocument(document);

                        // Hide listings reserved by another buyer.
                        boolean reservedByAnotherBuyer =
                                listing.hasActiveReservation()
                                        && !listing.reservationBuyerId.equals(currentBuyerId);

                        if (!reservedByAnotherBuyer) {
                            availableListings.add(listing);
                        }
                    }

                    callback.onResult(sortedListings(availableListings));
                })
                .addOnFailureListener(callback::onError);
    }


    public void delete(String listingId, String sellerId, WriteCallback callback) {
        if (listingId == null || listingId.trim().isEmpty()
                || sellerId == null || sellerId.trim().isEmpty()) {
            callback.onError(new Exception("Invalid listing."));
            return;
        }
        get(listingId, new ListingCallback() {
            @Override
            public void onResult(Listing listing) {
                if (!sellerId.equals(listing.sellerId)) {
                    callback.onError(new Exception("You can only delete your own listings."));
                    return;
                }
                if (!ListingFilters.canDelete(listing)) {
                    callback.onError(new Exception("Only active listings can be deleted."));
                    return;
                }
                deletePhotosThenDocument(listing, callback);
            }

            @Override
            public void onError(Exception error) {
                callback.onError(error);
            }
        });
    }

    public void updateStatus(String listingId, String status, WriteCallback callback) {
        if (listingId == null || listingId.trim().isEmpty()) {
            callback.onError(new Exception("Invalid listing."));
            return;
        }
        db.collection("listings").document(listingId)
                .update("status", status)
                .addOnSuccessListener(unused -> callback.onSuccess(listingId))
                .addOnFailureListener(callback::onError);
    }

    public void get(String listingId, ListingCallback callback) {
        db.collection("listings").document(listingId).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        callback.onError(new Exception("Listing not found"));
                        return;
                    }
                    callback.onResult(Listing.fromDocument(document));
                })
                .addOnFailureListener(callback::onError);
    }

    public void sellerName(String sellerId, NameCallback callback) {
        if (sellerId == null || sellerId.isEmpty()) {
            callback.onResult("");
            return;
        }
        db.collection("users").document(sellerId).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("fullName");
                    callback.onResult(name == null ? "" : name);
                })
                .addOnFailureListener(error -> callback.onResult(""));
    }

    private void write(String listingId, String sellerId, String title, String price,
                       String status, String category, String condition, String description,
                       String pickupArea, Double pickupLat, Double pickupLng, String pickupPlaceId,
                       List<String> imageUrls, boolean creating,
                       WriteCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put("sellerId", sellerId);
        data.put("title", title);
        data.put("price", price);
        data.put("status", status);
        data.put("category", category);
        data.put("condition", condition);
        data.put("description", description);
        data.put("pickupArea", pickupArea);
        data.put("pickupLat", pickupLat);
        data.put("pickupLng", pickupLng);
        data.put("pickupPlaceId", pickupPlaceId == null ? "" : pickupPlaceId);
        data.put("imageUrls", imageUrls == null ? new ArrayList<>() : imageUrls);
        if (creating) {
            data.put("createdAt", FieldValue.serverTimestamp());
        }
        db.collection("listings").document(listingId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(unused -> callback.onSuccess(listingId))
                .addOnFailureListener(callback::onError);
    }

    private void upload(String sellerId, String listingId, List<Uri> photos,
                        UrlCallback onSuccess, WriteCallback onError) {
        if (photos == null || photos.isEmpty()) {
            onSuccess.onUrls(new ArrayList<>());
            return;
        }
        List<Task<Uri>> uploads = new ArrayList<>();
        for (int index = 0; index < photos.size(); index++) {
            StorageReference file = storage.getReference()
                    .child("listings")
                    .child(sellerId)
                    .child(listingId)
                    .child(index + ".jpg");
            Uri photo = photos.get(index);
            uploads.add(file.putFile(photo).continueWithTask(task -> {
                if (!task.isSuccessful()) {
                    Exception error = task.getException();
                    throw error != null ? error : new Exception("Photo upload failed");
                }
                return file.getDownloadUrl();
            }));
        }
        Tasks.whenAllSuccess(uploads).addOnSuccessListener(results -> {
            List<String> urls = new ArrayList<>();
            for (Object result : results) {
                urls.add(String.valueOf(result));
            }
            onSuccess.onUrls(urls);
        }).addOnFailureListener(onError::onError);
    }


    private List<Listing> sortedListings(List<Listing> listings) {

        Collections.sort(listings, (left, right) ->
                Long.compare(right.createdAtMillis, left.createdAtMillis));

        return listings;
    }

    private List<Listing> sorted(List<DocumentSnapshot> documents) {

        List<Listing> listings = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            listings.add(Listing.fromDocument(document));
        }
        Collections.sort(listings, (left, right) ->
                Long.compare(right.createdAtMillis, left.createdAtMillis));
        return listings;
    }

    private void deletePhotosThenDocument(Listing listing, WriteCallback callback) {
        StorageReference folder = storage.getReference()
                .child("listings")
                .child(listing.sellerId)
                .child(listing.id);
        folder.listAll()
                .addOnSuccessListener(list -> {
                    List<Task<Void>> deletes = new ArrayList<>();
                    for (StorageReference item : list.getItems()) {
                        deletes.add(item.delete());
                    }
                    Tasks.whenAll(deletes)
                            .addOnCompleteListener(task -> deleteDocument(listing.id, callback));
                })
                .addOnFailureListener(error -> deleteDocument(listing.id, callback));
    }

    private void deleteDocument(String listingId, WriteCallback callback) {
        db.collection("listings").document(listingId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess(listingId))
                .addOnFailureListener(callback::onError);
    }

    private interface UrlCallback {
        void onUrls(List<String> urls);
    }
}
