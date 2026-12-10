/*
 * Copyright (C) 2026 IzumiYouka / OneirAeon
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.deviceinfo.aboutphone;

import android.app.ActivityManager;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.StatFs;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Size;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.android.internal.os.PowerProfile;
import com.android.settings.R;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Populates the About phone device card with live hardware and ROM metadata. */
final class AboutCardBinder {

    private AboutCardBinder() {}

    static void bind(Context ctx, View root) {
        banner(ctx, root);
        setText(root, R.id.about_brand_sub, marketName());
        setText(root, R.id.about_brand, "crDroid");
        setText(root, R.id.about_brand_ver, romVersionDisplay(ctx));
        setText(root, R.id.about_brand_note, "Android " + Build.VERSION.RELEASE + " · " + codename());

        tile(root.findViewById(R.id.about_tile_a), ctx);
        tile(root.findViewById(R.id.about_tile_b), ctx);
        setText(root, R.id.about_tile_a_label, ctx.getString(R.string.about_card_device_name));
        setText(root, R.id.about_tile_a_val, marketName());

        ImageView logo = root.findViewById(R.id.about_tile_a_logo);
        if (logo != null && isXiaomiBrand()) {
            logo.setImageResource(R.drawable.ic_about_mi_logo);
            logo.setColorFilter(primaryText(ctx));
            logo.setVisibility(View.VISIBLE);
        }

        long total = stat(true);
        long free = stat(false);
        setText(root, R.id.about_tile_b_label, ctx.getString(R.string.about_card_storage));
        setText(root, R.id.about_tile_b_val, gb(total - free) + " / " + gb(total));
        ProgressBar pb = root.findViewById(R.id.about_tile_b_bar);
        if (pb != null && total > 0) {
            pb.setMax(1000);
            pb.setProgress((int) ((total - free) * 1000 / total));
        }

        LinearLayout rows = root.findViewById(R.id.about_rows);
        if (rows == null) return;
        rows.removeAllViews();
        rows.setBackground(card(ctx, 20));
        addRow(rows, ctx, ctx.getString(R.string.about_card_processor), soc());
        addRow(rows, ctx, ctx.getString(R.string.about_card_battery), battery(ctx));
        addRow(rows, ctx, ctx.getString(R.string.about_card_ram), ram(ctx));
        addRow(rows, ctx, ctx.getString(R.string.about_card_display), display(ctx));
        addRow(rows, ctx, ctx.getString(R.string.about_card_camera), camera(ctx));
        addRow(rows, ctx, ctx.getString(R.string.about_card_kernel),
                System.getProperty("os.version"));
    }

    private static boolean isXiaomiBrand() {
        String brand = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.ROOT);
        return brand.contains("xiaomi") || brand.contains("poco") || brand.contains("redmi");
    }

    private static String codename() {
        switch (Build.VERSION.RELEASE) {
            case "14": return "Upside Down Cake";
            case "13": return "Tiramisu";
            case "12": return "Snow Cone";
            case "11": return "Red Velvet Cake";
            case "10": return "Queen Cake";
            default: return Build.VERSION.CODENAME;
        }
    }

    private static String display(Context ctx) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        WindowManager wm = ctx.getSystemService(WindowManager.class);
        Display d = wm != null ? wm.getDefaultDisplay() : null;
        DisplayMetrics real = new DisplayMetrics();
        if (d != null) {
            try {
                d.getRealMetrics(real);
            } catch (Throwable t) {
                real = dm;
            }
        } else {
            real = dm;
        }
        double wIn = real.widthPixels / (double) real.xdpi;
        double hIn = real.heightPixels / (double) real.ydpi;
        double inches = Math.sqrt(wIn * wIn + hIn * hIn);
        if (!(inches > 1 && inches < 20)) {
            return real.widthPixels + " × " + real.heightPixels;
        }
        return String.format(Locale.US, "%.2f\" · %d × %d", inches,
                real.widthPixels, real.heightPixels);
    }

    private static int primaryText(Context ctx) {
        TypedValue tv = new TypedValue();
        if (ctx.getTheme().resolveAttribute(android.R.attr.textColorPrimary, tv, true)) {
            ColorStateList csl =
                    ctx.getResources().getColorStateList(tv.resourceId, ctx.getTheme());
            if (csl != null) return csl.getDefaultColor();
        }
        return 0xFFFFFFFF;
    }

    private static void banner(Context ctx, View root) {
        View banner = root.findViewById(R.id.about_banner);
        if (banner == null) return;
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF2E1F5E, 0xFF23408F, 0xFF5FC8DB});
        g.setCornerRadius(dp(ctx, 22));
        banner.setBackground(g);
        banner.setClipToOutline(true);

        ImageView img = banner.findViewById(R.id.about_banner_img);
        View scrim = banner.findViewById(R.id.about_banner_scrim);
        if (img == null || scrim == null) return;
        try {
            Drawable wp = WallpaperManager.getInstance(ctx).getDrawable();
            if (wp != null) {
                img.setImageDrawable(wp);
                img.setVisibility(View.VISIBLE);
                scrim.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
            // Keep gradient fallback when wallpaper cannot be read.
        }
    }

    private static void tile(View v, Context ctx) {
        if (v == null) return;
        v.setBackground(card(ctx, 20));
    }

    private static GradientDrawable card(Context ctx, int radius) {
        int color = surface(ctx);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(ctx, radius));
        g.setStroke(dp(ctx, 1), isLight(color) ? 0x1A000000 : 0x14FFFFFF);
        return g;
    }

    private static boolean isLight(int color) {
        double lum = (0.299 * ((color >> 16) & 0xFF) + 0.587 * ((color >> 8) & 0xFF)
                + 0.114 * (color & 0xFF)) / 255.0;
        return lum > 0.5;
    }

    private static int surface(Context ctx) {
        int[] attrs = new int[]{
                com.google.android.material.R.attr.colorSurfaceVariant,
                android.R.attr.colorBackgroundFloating,
        };
        for (int attr : attrs) {
            TypedValue tv = new TypedValue();
            if (ctx.getTheme().resolveAttribute(attr, tv, true)
                    && tv.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return tv.data;
            }
        }
        boolean night = (ctx.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return night ? 0xFF1C1C1E : 0xFFF2F2F7;
    }

    private static void setText(View root, int id, String text) {
        TextView tv = root.findViewById(id);
        if (tv == null) return;
        tv.setText(TextUtils.isEmpty(text) ? "—" : text);
    }

    private static void addRow(LinearLayout parent, Context ctx, String label, String value) {
        if (value == null) return;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 18), dp(ctx, 13), dp(ctx, 18), dp(ctx, 13));

        TextView l = new TextView(ctx);
        l.setText(label);
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        l.setTextColor(primaryText(ctx));
        l.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(l);

        TextView r = new TextView(ctx);
        r.setText(value);
        r.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        r.setGravity(Gravity.END);
        r.setTextColor(primaryText(ctx));
        row.addView(r);

        if (parent.getChildCount() > 0) parent.addView(divider(ctx));
        parent.addView(row);
    }

    private static View divider(Context ctx) {
        View line = new View(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        lp.leftMargin = dp(ctx, 18);
        lp.rightMargin = dp(ctx, 18);
        line.setLayoutParams(lp);
        line.setBackgroundColor(isLight(surface(ctx)) ? 0x14000000 : 0x1FFFFFFF);
        return line;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static String marketName() {
        String n = SystemProperties.get("ro.product.marketname", "");
        return TextUtils.isEmpty(n) ? Build.MODEL : n;
    }

    private static String romVersionDisplay(Context ctx) {
        String raw = SystemProperties.get("ro.crdroid.build.version", "");
        String baseVer = Build.VERSION.RELEASE;
        int i = raw.lastIndexOf("-v");
        if (i >= 0 && i + 2 < raw.length()) {
            baseVer = raw.substring(i + 2);
            int dash = baseVer.indexOf('-');
            if (dash > 0) {
                baseVer = baseVer.substring(0, dash);
            }
        }
        String edition = ctx.getString(R.string.about_card_edition_suffix);
        return TextUtils.isEmpty(edition) ? baseVer : baseVer + " · " + edition;
    }

    private static String soc() {
        String maker = Build.SOC_MANUFACTURER;
        if ("QTI".equalsIgnoreCase(maker)) maker = "Qualcomm";
        if (TextUtils.isEmpty(maker)) return Build.SOC_MODEL;
        return maker + " " + Build.SOC_MODEL;
    }

    private static String camera(Context ctx) {
        List<Integer> front = new ArrayList<>();
        List<Integer> back = new ArrayList<>();
        vendorSensors(front, back);
        if (front.isEmpty() && back.isEmpty()) halCameras(ctx, front, back);
        Collections.sort(front, Collections.reverseOrder());
        Collections.sort(back, Collections.reverseOrder());
        StringBuilder s = new StringBuilder();
        if (!front.isEmpty()) {
            s.append(ctx.getString(R.string.about_card_camera_front))
                    .append(' ').append(join(front)).append(" MP");
        }
        if (!back.isEmpty()) {
            if (s.length() > 0) s.append('\n');
            s.append(ctx.getString(R.string.about_card_camera_rear))
                    .append(' ').append(join(back)).append(" MP");
        }
        return s.length() == 0 ? null : s.toString();
    }

    private static void vendorSensors(List<Integer> front, List<Integer> back) {
        String info = SystemProperties.get("persist.vendor.camera.mi.module.info", "")
                + ";" + SystemProperties.get("persist.vendor.camera.mi.module.infoext", "");
        for (String entry : info.split(";")) {
            int eq = entry.indexOf('=');
            if (eq <= 0) continue;
            String slot = entry.substring(0, eq).trim();
            String sensor = entry.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
            int us = sensor.indexOf('_');
            if (us > 0) sensor = sensor.substring(0, us);
            int mp = megapixels(sensor);
            if (mp <= 0) continue;
            List<Integer> into = slot.startsWith("front") ? front : back;
            if (!into.contains(mp)) into.add(mp);
        }
    }

    private static int megapixels(String sensor) {
        switch (sensor) {
            case "imx582": return 48;
            case "imx355": return 8;
            case "s5k5e9": return 5;
            case "s5k3t2": return 20;
            case "imx586": return 48;
            case "imx686": return 64;
            case "imx766": return 50;
            case "ov64b": return 64;
            default: return 0;
        }
    }

    private static void halCameras(Context ctx, List<Integer> front, List<Integer> back) {
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return;
            for (String cid : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(cid);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                Size px = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                if (facing == null || px == null) continue;
                int mp = Math.round(px.getWidth() * px.getHeight() / 1_000_000f);
                if (mp <= 0) continue;
                List<Integer> into =
                        facing == CameraCharacteristics.LENS_FACING_FRONT ? front : back;
                if (!into.contains(mp)) into.add(mp);
            }
        } catch (Throwable ignored) {
        }
    }

    private static String join(List<Integer> v) {
        StringBuilder s = new StringBuilder();
        for (int n : v) {
            if (s.length() > 0) s.append('+');
            s.append(n);
        }
        return s.toString();
    }

    private static String battery(Context ctx) {
        try (BufferedReader r = new BufferedReader(
                new FileReader("/sys/class/power_supply/battery/charge_full_design"))) {
            long uah = Long.parseLong(r.readLine().trim());
            if (uah > 100000) return Math.round(uah / 1000.0) + " mAh";
        } catch (Throwable ignored) {
        }
        try {
            PowerProfile profile = new PowerProfile(ctx);
            double mah = profile.getBatteryCapacity();
            if (mah > 1000) return Math.round(mah) + " mAh";
        } catch (Throwable ignored) {
        }
        try {
            BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int uah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
                if (uah > 1000) return Math.round(uah / 1000.0) + " mAh";
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String ram(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return null;
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long swap = swapTotal();
        return gb(mi.totalMem) + (swap > 0 ? " + " + gb(swap) : "");
    }

    private static long swapTotal() {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("SwapTotal:")) {
                    return Long.parseLong(line.trim().split("\\s+")[1]) * 1024L;
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static long stat(boolean total) {
        try {
            StatFs s = new StatFs("/data");
            return total ? s.getBlockCountLong() * s.getBlockSizeLong()
                         : s.getAvailableBlocksLong() * s.getBlockSizeLong();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static String gb(long bytes) {
        if (bytes <= 0) return "—";
        return String.format(Locale.getDefault(), "%.1f GB", bytes / 1e9);
    }
}
