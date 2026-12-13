package com.smartexpense.utils;

import android.content.Context;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.smartexpense.R;
import java.util.Locale;

/**
 * Resolves consistent icons and accent colors for expense and income categories.
 */
public final class CategoryStyleHelper {

    private CategoryStyleHelper() {
    }

    public static void applyAppearance(Context context, String category, boolean isIncome,
                                       ImageView ivIcon, TextView tvCategoryBadge) {
        int iconRes;
        int colorRes;

        if (isIncome) {
            colorRes = R.color.status_good;
            String normalized = category != null ? category.toLowerCase(Locale.ROOT) : "";
            switch (normalized) {
                case "freelance":
                case "business":
                case "interest":
                    iconRes = R.drawable.ic_trending_up;
                    break;
                case "refund":
                    iconRes = R.drawable.ic_bills;
                    break;
                case "salary":
                default:
                    iconRes = R.drawable.ic_wallet;
                    break;
            }
        } else {
            iconRes = R.drawable.ic_other;
            colorRes = R.color.cat_other;
            if (category != null) {
                switch (category.toLowerCase(Locale.ROOT)) {
                    case "food":
                        iconRes = R.drawable.ic_food;
                        colorRes = R.color.cat_food;
                        break;
                    case "transport":
                        iconRes = R.drawable.ic_transport;
                        colorRes = R.color.cat_transport;
                        break;
                    case "shopping":
                        iconRes = R.drawable.ic_shopping;
                        colorRes = R.color.cat_shopping;
                        break;
                    case "bills":
                        iconRes = R.drawable.ic_bills;
                        colorRes = R.color.cat_bills;
                        break;
                    case "health":
                        iconRes = R.drawable.ic_health;
                        colorRes = R.color.cat_health;
                        break;
                    case "education":
                        iconRes = R.drawable.ic_education;
                        colorRes = R.color.cat_education;
                        break;
                    case "entertainment":
                        iconRes = R.drawable.ic_entertainment;
                        colorRes = R.color.cat_entertainment;
                        break;
                }
            }
        }

        int color = ContextCompat.getColor(context, colorRes);
        ivIcon.setImageResource(iconRes);
        ivIcon.setColorFilter(color);
        tvCategoryBadge.setTextColor(color);
    }
}
