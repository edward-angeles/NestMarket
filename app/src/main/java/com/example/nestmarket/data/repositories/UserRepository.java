package com.example.nestmarket.data.repositories;

import android.net.Uri;

import com.example.nestmarket.data.models.UserProfile;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public final class UserRepository {

    public interface ProfileCallback {
        void onResult(UserProfile profile);

        void onError(Exception error);
    }

    public interface WriteCallback {
        void onSuccess();

        void onError(Exception error);
    }

    public interface PhotoCallback {
        void onSuccess(String photoUrl);

        void onError(Exception error);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseStorage storage = FirebaseStorage.getInstance();

    public void load(String userId, ProfileCallback callback) {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        callback.onError(new Exception("Profile information not found"));
                        return;
                    }
                    callback.onResult(UserProfile.fromDocument(document));
                })
                .addOnFailureListener(callback::onError);
    }

    public void update(String userId, Map<String, Object> updates, WriteCallback callback) {
        db.collection("users").document(userId)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    public void uploadPhoto(String userId, Uri photo, PhotoCallback callback) {
        StorageReference file = storage.getReference()
                .child("profiles")
                .child(userId)
                .child("avatar.jpg");
        file.putFile(photo).continueWithTask(task -> {
            if (!task.isSuccessful()) {
                Exception error = task.getException();
                throw error != null ? error : new Exception("Photo upload failed");
            }
            return file.getDownloadUrl();
        }).addOnSuccessListener(uri -> {
            String photoUrl = uri.toString();
            Map<String, Object> updates = new HashMap<>();
            updates.put("photoUrl", photoUrl);
            update(userId, updates, new WriteCallback() {
                @Override
                public void onSuccess() {
                    callback.onSuccess(photoUrl);
                }

                @Override
                public void onError(Exception error) {
                    callback.onError(error);
                }
            });
        }).addOnFailureListener(callback::onError);
    }
}
