package com.example.nestmarket.utils;

import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

public final class ProfileAvatars {

    private ProfileAvatars() {
    }

    public static void bind(TextView initialsView, ImageView photoView, String fullName, String photoUrl) {
        initialsView.setText(ProfileInitials.fromName(fullName));
        if (TextUtils.isEmpty(photoUrl)) {
            photoView.setVisibility(View.GONE);
            initialsView.setVisibility(View.VISIBLE);
            Glide.with(photoView).clear(photoView);
            photoView.setImageDrawable(null);
            return;
        }
        initialsView.setVisibility(View.GONE);
        photoView.setVisibility(View.VISIBLE);
        Glide.with(photoView).load(photoUrl).centerCrop().into(photoView);
    }

    public static void showLocalPhoto(TextView initialsView, ImageView photoView, android.net.Uri uri) {
        if (uri == null) {
            return;
        }
        initialsView.setVisibility(View.GONE);
        photoView.setVisibility(View.VISIBLE);
        photoView.setImageURI(uri);
    }
}
