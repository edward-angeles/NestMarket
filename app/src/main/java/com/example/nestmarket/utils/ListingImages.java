package com.example.nestmarket.utils;

import android.text.TextUtils;
import android.widget.ImageView;

import com.bumptech.glide.Glide;

public final class ListingImages {

    private ListingImages() {
    }

    public static void load(ImageView view, String url) {
        if (TextUtils.isEmpty(url)) {
            Glide.with(view).clear(view);
            view.setImageDrawable(null);
            return;
        }
        Glide.with(view).load(url).centerCrop().into(view);
    }
}
