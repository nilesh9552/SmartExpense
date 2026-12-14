package com.smartexpense.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

/**
 * Stores compressed receipt images locally inside app-private filesDir so
 * attachments survive picker URI permission revocation and remain offline-safe.
 */
public final class ReceiptStorageHelper {

    private static final String RECEIPTS_DIR = "receipts";
    private static final int MAX_DIM = 1280;

    private ReceiptStorageHelper() {
    }

    public static String saveReceiptFromUri(Context context, Uri sourceUri) {
        if (context == null || sourceUri == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(sourceUri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int sampleSize = 1;
            int largest = Math.max(bounds.outWidth, bounds.outHeight);
            while (largest / sampleSize > MAX_DIM) {
                sampleSize *= 2;
            }

            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sampleSize;
            Bitmap bitmap;
            try (InputStream is = context.getContentResolver().openInputStream(sourceUri)) {
                if (is == null) return null;
                bitmap = BitmapFactory.decodeStream(is, null, decodeOpts);
            }
            if (bitmap == null) return null;

            File dir = new File(context.getFilesDir(), RECEIPTS_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                bitmap.recycle();
                return null;
            }

            File outFile = new File(dir, "receipt_" + UUID.randomUUID() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            } finally {
                bitmap.recycle();
            }
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static void openReceipt(Context context, String path) {
        if (context == null || path == null || path.trim().isEmpty()) return;
        File file = new File(path);
        if (!file.exists()) {
            Toast.makeText(context, "Receipt image is not available on this device.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "image/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, "View Receipt"));
        } catch (Exception e) {
            Toast.makeText(context, "No image viewer app found.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void deleteReceiptFile(String path) {
        if (path == null || path.trim().isEmpty()) return;
        try {
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ignored) {
        }
    }
}
