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
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.RenderEffect;
import android.graphics.Shader;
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
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.internal.os.PowerProfile;
import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.deviceinfo.firmwareversion.FirmwareVersionSettings;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Populates the M3E Asymmetric Bento About phone header with live hardware and ROM metadata. */
final class AboutCardBinder {

    private AboutCardBinder() {}

    static void bind(Context ctx, View root) {
        bindBanner(ctx, root);

        int surfaceBright = resolveThemeColor(ctx,
                com.android.settingslib.widget.theme.R.color.settingslib_materialColorSurfaceBright,
                0xFF262930, 0xFFFFFFFF);
        int surfaceHigh = resolveThemeColor(ctx,
                com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorSurfaceContainerHigh,
                0xFF1E2025, 0xFFEAEEF6);
        int secondaryContainer = resolveThemeColor(ctx,
                com.android.settingslib.widget.theme.R.color
                        .settingslib_materialColorSecondaryContainer,
                0xFF2D333F, 0xFFE3E8F2);
        int primary = resolveThemeColor(ctx,
                com.android.settingslib.widget.theme.R.color.settingslib_materialColorPrimary,
                0xFFA8C7FA, 0xFF1A56B8);

        setCardBg(root.findViewById(R.id.about_tile_device), ctx, surfaceBright, 24, true);
        setCardBg(root.findViewById(R.id.about_tile_storage), ctx, surfaceBright, 24, true);
        setCardBg(root.findViewById(R.id.about_strip_soc), ctx, surfaceHigh, 20, true);
        setCardBg(root.findViewById(R.id.about_tile_ram), ctx, surfaceHigh, 18, true);
        setCardBg(root.findViewById(R.id.about_tile_battery), ctx, surfaceHigh, 18, true);
        setCardBg(root.findViewById(R.id.about_tile_display), ctx, surfaceHigh, 18, true);
        setCardBg(root.findViewById(R.id.about_tile_camera), ctx, surfaceHigh, 18, true);
        setCardBg(root.findViewById(R.id.about_pill_kernel), ctx, secondaryContainer, 999, false);

        // Device tile
        setText(root, R.id.about_tile_device_val, marketName());
        setText(root, R.id.about_tile_device_code, Build.DEVICE);
        ImageView logo = root.findViewById(R.id.about_tile_device_logo);
        if (logo != null) {
            if (isXiaomiBrand()) {
                logo.setImageResource(R.drawable.ic_about_mi_logo);
                logo.setColorFilter(primaryText(ctx));
                logo.setVisibility(View.VISIBLE);
            } else {
                logo.setVisibility(View.GONE);
            }
        }

        // Storage tile + rounded ring gauge
        long total = stat(true);
        long free = stat(false);
        long used = Math.max(0L, total - free);
        setText(root, R.id.about_tile_storage_used, gb(used));
        setText(root, R.id.about_tile_storage_total,
                ctx.getString(R.string.about_card_storage_of, gb(total)));
        StorageRingView ring = root.findViewById(R.id.about_storage_ring);
        if (ring != null) {
            ring.setColors(secondaryContainer, primary);
            ring.setProgress(total > 0 ? (float) used / (float) total : 0f);
        }

        // Specs
        setText(root, R.id.about_val_soc, soc());
        setText(root, R.id.about_val_ram, ram(ctx));
        setText(root, R.id.about_val_battery, battery(ctx));
        setText(root, R.id.about_val_display, display(ctx));
        setText(root, R.id.about_val_camera, camera(ctx));
        setText(root, R.id.about_val_kernel, System.getProperty("os.version"));
    }

    private static void bindBanner(Context ctx, View root) {
        View banner = root.findViewById(R.id.about_banner);
        if (banner == null) return;

        GradientDrawable fallback = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1B1940, 0xFF233C84, 0xFF2B6F93});
        fallback.setCornerRadius(dp(ctx, 28));
        banner.setBackground(fallback);
        banner.setClipToOutline(true);

        ImageView img = banner.findViewById(R.id.about_banner_img);
        View scrim = banner.findViewById(R.id.about_banner_scrim);
        if (img != null && scrim != null) {
            try {
                Drawable wp = WallpaperManager.getInstance(ctx).getDrawable();
                if (wp != null) {
                    img.setImageDrawable(wp);
                    img.setRenderEffect(RenderEffect.createBlurEffect(
                            28f, 28f, Shader.TileMode.CLAMP));
                    img.setVisibility(View.VISIBLE);
                    scrim.setVisibility(View.VISIBLE);
                } else {
                    img.setVisibility(View.GONE);
                    scrim.setVisibility(View.GONE);
                }
            } catch (Throwable ignored) {
                img.setVisibility(View.GONE);
                scrim.setVisibility(View.GONE);
            }
        }

        TextView badge = root.findViewById(R.id.about_variant_badge);
        if (badge != null) {
            String variant = SystemProperties.get("ro.oneiraeon.build.variant", "").trim();
            if (!TextUtils.isEmpty(variant)) {
                badge.setText(variant.toUpperCase(Locale.ROOT));
                badge.setVisibility(View.VISIBLE);
            } else {
                badge.setVisibility(View.GONE);
            }
        }

        setText(root, R.id.about_brand_sub, "OneirAeon");
        setText(root, R.id.about_brand, "crDroid");
        setText(root, R.id.about_brand_ver, romVersionShort());
        setText(root, R.id.about_brand_note, "Android " + Build.VERSION.RELEASE);

        banner.setOnClickListener(v -> new SubSettingLauncher(v.getContext())
                .setDestination(FirmwareVersionSettings.class.getName())
                .setSourceMetricsCategory(SettingsEnums.DEVICEINFO)
                .launch());
    }

    private static void setCardBg(View v, Context ctx, int color, int radiusDp, boolean stroke) {
        if (v == null) return;
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(ctx, radiusDp));
        if (stroke) {
            g.setStroke(Math.max(1, dp(ctx, 1)), isLight(color) ? 0x0F000000 : 0x14FFFFFF);
        }
        v.setBackground(g);
    }

    private static int resolveThemeColor(Context ctx, int resId, int darkFallback,
            int lightFallback) {
        try {
            return ctx.getColor(resId);
        } catch (Throwable ignored) {
            boolean night = (ctx.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            return night ? darkFallback : lightFallback;
        }
    }

    private static boolean isLight(int color) {
        double lum = (0.299 * ((color >> 16) & 0xFF) + 0.587 * ((color >> 8) & 0xFF)
                + 0.114 * (color & 0xFF)) / 255.0;
        return lum > 0.5;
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

    private static boolean isXiaomiBrand() {
        String brand = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(Locale.ROOT);
        return brand.contains("xiaomi") || brand.contains("poco") || brand.contains("redmi");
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
            return real.widthPixels + "×" + real.heightPixels;
        }
        return String.format(Locale.US, "%.2f\" · %d×%d", inches,
                real.widthPixels, real.heightPixels);
    }

    private static void setText(View root, int id, String text) {
        TextView tv = root.findViewById(id);
        if (tv == null) return;
        tv.setText(TextUtils.isEmpty(text) ? "—" : text);
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static String marketName() {
        String n = SystemProperties.get("ro.product.marketname", "");
        return TextUtils.isEmpty(n) ? Build.MODEL : n;
    }

    private static String romVersionShort() {
        String raw = SystemProperties.get("ro.crdroid.build.version", "");
        int i = raw.lastIndexOf("-v");
        if (i >= 0 && i + 2 < raw.length()) {
            String baseVer = raw.substring(i + 2);
            int dash = baseVer.indexOf('-');
            if (dash > 0) {
                baseVer = baseVer.substring(0, dash);
            }
            return "v" + baseVer;
        }
        return Build.VERSION.RELEASE;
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
        if (!back.isEmpty() && !front.isEmpty()) {
            return join(back) + " / " + join(front) + " MP";
        }
        if (!back.isEmpty()) {
            return join(back) + " MP";
        }
        if (!front.isEmpty()) {
            return join(front) + " MP";
        }
        return null;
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
        return gbNum(mi.totalMem) + (swap > 0 ? " + " + gb(swap) : " GB");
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

    private static String gbNum(long bytes) {
        if (bytes <= 0) return "—";
        return String.format(Locale.getDefault(), "%.1f", bytes / 1e9);
    }

    private static String gb(long bytes) {
        if (bytes <= 0) return "—";
        return String.format(Locale.getDefault(), "%.1f GB", bytes / 1e9);
    }
}
