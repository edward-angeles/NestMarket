package com.example.nestmarket.utils;

import android.content.Intent;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.authentication.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.functions.FirebaseFunctions;

public final class AccountDeletion {

    private AccountDeletion() {
    }

    public static void confirmAndDelete(AppCompatActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete account?")
                .setMessage("This permanently deletes your profile, listings, orders, cart, favorites, and photos. This cannot be undone.")
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Delete", (dialog, which) -> delete(activity))
                .show();
    }

    private static void delete(AppCompatActivity activity) {
        Toast.makeText(activity, "Deleting account...", Toast.LENGTH_SHORT).show();
        FirebaseFunctions.getInstance("northamerica-northeast1")
                .getHttpsCallable("deleteAccount")
                .call()
                .addOnSuccessListener(result -> {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(activity, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                })
                .addOnFailureListener(error -> Toast.makeText(
                        activity,
                        error.getMessage() == null ? "Could not delete account." : error.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
    }
}
