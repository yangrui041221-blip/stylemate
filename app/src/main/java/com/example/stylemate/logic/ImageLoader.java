package com.example.stylemate.logic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.stylemate.R;

import java.io.File;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Simple asynchronous bitmap loader with an in-memory LruCache.
 * Loads both bundled asset images ("garments/...") and user-saved local files.
 */
public class ImageLoader {
    private static final int CACHE_SIZE_KB = 12 * 1024;
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(CACHE_SIZE_KB) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public static void load(Context context, final String path, final ImageView imageView, final int reqSizePx) {
        if (path == null || path.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_garment_placeholder);
            return;
        }
        final String cacheKey = path + "@" + reqSizePx;
        imageView.setTag(cacheKey);

        Bitmap cached = CACHE.get(cacheKey);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        imageView.setImageResource(R.drawable.ic_garment_placeholder);
        final Context appContext = context.getApplicationContext();
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap decoded = decodeBitmap(appContext, path, reqSizePx);
                if (decoded != null) {
                    CACHE.put(cacheKey, decoded);
                }
                MAIN_HANDLER.post(new Runnable() {
                    @Override
                    public void run() {
                        if (cacheKey.equals(imageView.getTag())) {
                            if (decoded != null) {
                                imageView.setImageBitmap(decoded);
                            } else {
                                imageView.setImageResource(R.drawable.ic_garment_placeholder);
                            }
                        }
                    }
                });
            }
        });
    }

    private static Bitmap decodeBitmap(Context context, String path, int reqSizePx) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;

            if (path.startsWith("/")) {
                File file = new File(path);
                if (!file.exists()) return null;
                BitmapFactory.decodeFile(path, bounds);
            } else {
                try (InputStream is = context.getAssets().open(path)) {
                    BitmapFactory.decodeStream(is, null, bounds);
                }
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = calculateInSampleSize(bounds, reqSizePx, reqSizePx);

            if (path.startsWith("/")) {
                return BitmapFactory.decodeFile(path, opts);
            } else {
                try (InputStream is = context.getAssets().open(path)) {
                    return BitmapFactory.decodeStream(is, null, opts);
                }
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        int height = options.outHeight;
        int width = options.outWidth;
        int inSampleSize = 1;
        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
