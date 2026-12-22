package com.signalai.debugh;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int REFRESH_INTERVAL_MS = 15_000;
    private static final int COLOR_INK = 0xFF1E2B29;
    private static final int COLOR_MUTED = 0xFF77827F;
    private static final int COLOR_ACCENT = 0xFF286B63;
    private static final int COLOR_BACKGROUND = 0xFFF5F7F6;
    private static final int COLOR_CARD = 0xFFFFFFFF;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ConnectivityManager connectivityManager;
    private boolean receiverRegistered;
    private TextView deviceName;
    private TextView androidVersion;
    private TextView architecture;
    private TextView memoryValue;
    private TextView memoryDetail;
    private TextView storageValue;
    private TextView storageDetail;
    private ProgressBar storageProgress;
    private TextView networkValue;
    private TextView networkDetail;
    private TextView batteryValue;
    private TextView batteryDetail;
    private TextView lastUpdated;

    private final Runnable periodicRefresh = new Runnable() {
        @Override
        public void run() {
            refreshDiagnostics();
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBattery(intent);
        }
    };

    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    handler.post(MainActivity.this::refreshDiagnostics);
                }

                @Override
                public void onLost(Network network) {
                    handler.post(MainActivity.this::refreshDiagnostics);
                }

                @Override
                public void onCapabilitiesChanged(
                        Network network, NetworkCapabilities capabilities) {
                    handler.post(MainActivity.this::refreshDiagnostics);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        connectivityManager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        setContentView(createDashboard());
        refreshDiagnostics();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter batteryFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(batteryReceiver, batteryFilter);
        }
        receiverRegistered = true;
        connectivityManager.registerDefaultNetworkCallback(networkCallback);
        handler.postDelayed(periodicRefresh, REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(periodicRefresh);
        if (receiverRegistered) {
            unregisterReceiver(batteryReceiver);
            receiverRegistered = false;
        }
        connectivityManager.unregisterNetworkCallback(networkCallback);
        super.onStop();
    }

    private View createDashboard() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(dp(20), dp(24), dp(20), dp(24));
        scrollView.setBackgroundColor(COLOR_BACKGROUND);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView eyebrow = text("DEVICE HEALTH", 11, COLOR_ACCENT, true);
        eyebrow.setLetterSpacing(0.12f);
        content.addView(eyebrow);
        content.addView(text("Debugh", 32, COLOR_INK, true),
                margins(0, 4, 0, 0));
        content.addView(text("Your device, at a glance.", 15, COLOR_MUTED, false),
                margins(0, 3, 0, 18));

        LinearLayout liveRow = new LinearLayout(this);
        liveRow.setGravity(Gravity.CENTER_VERTICAL);
        liveRow.setPadding(dp(12), dp(10), dp(12), dp(10));
        liveRow.setBackground(background(0xFFE6F2EF, 14));
        TextView liveDot = text("\u25cf", 13, COLOR_ACCENT, true);
        liveRow.addView(liveDot);
        TextView liveLabel = text("  Live diagnostics  \u00b7  refreshes every 15 sec", 12,
                COLOR_ACCENT, true);
        liveRow.addView(liveLabel);
        content.addView(liveRow, margins(0, 0, 0, 16));

        LinearLayout deviceCard = card();
        deviceCard.addView(text("DEVICE", 11, COLOR_MUTED, true));
        deviceName = text("Loading device...", 19, COLOR_INK, true);
        deviceCard.addView(deviceName, margins(0, 8, 0, 2));
        androidVersion = text("", 14, COLOR_MUTED, false);
        deviceCard.addView(androidVersion);
        architecture = text("", 13, COLOR_MUTED, false);
        deviceCard.addView(architecture, margins(0, 12, 0, 0));
        addCard(content, deviceCard);

        LinearLayout memoryCard = card();
        memoryCard.addView(text("MEMORY", 11, COLOR_MUTED, true));
        memoryValue = text("", 19, COLOR_INK, true);
        memoryCard.addView(memoryValue, margins(0, 8, 0, 2));
        memoryDetail = text("", 13, COLOR_MUTED, false);
        memoryCard.addView(memoryDetail);
        addCard(content, memoryCard);

        LinearLayout storageCard = card();
        storageCard.addView(text("STORAGE", 11, COLOR_MUTED, true));
        storageValue = text("", 19, COLOR_INK, true);
        storageCard.addView(storageValue, margins(0, 8, 0, 2));
        storageDetail = text("", 13, COLOR_MUTED, false);
        storageCard.addView(storageDetail);
        storageProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        storageProgress.setMax(100);
        storageProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(COLOR_ACCENT));
        storageProgress.setProgressBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFE8EEEC));
        storageCard.addView(storageProgress, margins(0, 14, 0, 0));
        addCard(content, storageCard);

        LinearLayout networkCard = card();
        networkCard.addView(text("NETWORK", 11, COLOR_MUTED, true));
        networkValue = text("", 19, COLOR_INK, true);
        networkCard.addView(networkValue, margins(0, 8, 0, 2));
        networkDetail = text("", 13, COLOR_MUTED, false);
        networkCard.addView(networkDetail);
        addCard(content, networkCard);

        LinearLayout batteryCard = card();
        batteryCard.addView(text("BATTERY", 11, COLOR_MUTED, true));
        batteryValue = text("", 19, COLOR_INK, true);
        batteryCard.addView(batteryValue, margins(0, 8, 0, 2));
        batteryDetail = text("", 13, COLOR_MUTED, false);
        batteryCard.addView(batteryDetail);
        addCard(content, batteryCard);

        Button refreshButton = new Button(this);
        refreshButton.setText("Refresh now");
        refreshButton.setAllCaps(false);
        refreshButton.setTextColor(0xFFFFFFFF);
        refreshButton.setTextSize(15);
        refreshButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        refreshButton.setBackground(background(COLOR_ACCENT, 14));
        refreshButton.setOnClickListener(view -> refreshDiagnostics());
        content.addView(refreshButton, margins(0, 4, 0, 8,
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        lastUpdated = text("", 12, COLOR_MUTED, false);
        lastUpdated.setGravity(Gravity.CENTER);
        content.addView(lastUpdated, margins(0, 2, 0, 0));
        return scrollView;
    }

    private void refreshDiagnostics() {
        updateDevice();
        updateMemory();
        updateStorage();
        updateNetwork();
        updateBattery(registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
        lastUpdated.setText("Updated " + DateFormat.getTimeInstance(DateFormat.SHORT)
                .format(new Date()));
    }

    private void updateDevice() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        String label = model.isEmpty() ? "Android device" : model;
        if (!manufacturer.isEmpty() && !model.toLowerCase(Locale.ROOT)
                .startsWith(manufacturer.toLowerCase(Locale.ROOT))) {
            label = manufacturer + " " + model;
        }
        deviceName.setText(label);
        androidVersion.setText("Android " + Build.VERSION.RELEASE + "  \u00b7  API "
                + Build.VERSION.SDK_INT);
        String[] abis = Build.SUPPORTED_ABIS;
        architecture.setText("Architecture  \u00b7  "
                + (abis.length == 0 ? "Unavailable" : abis[0]));
    }

    private void updateMemory() {
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        long total = info.totalMem;
        long available = info.availMem;
        long used = Math.max(0, total - available);
        memoryValue.setText(formatBytes(used) + " in use");
        memoryDetail.setText(formatBytes(available) + " available of " + formatBytes(total)
                + (info.lowMemory ? "  \u00b7  Low memory" : ""));
    }

    private void updateStorage() {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        long total = stat.getTotalBytes();
        long available = stat.getAvailableBytes();
        long used = Math.max(0, total - available);
        int percent = total == 0 ? 0 : (int) Math.min(100, Math.round(used * 100.0 / total));
        storageValue.setText(formatBytes(available) + " available");
        storageDetail.setText(formatBytes(used) + " used of " + formatBytes(total)
                + "  \u00b7  " + percent + "%");
        storageProgress.setProgress(percent);
    }

    private void updateNetwork() {
        Network active = connectivityManager.getActiveNetwork();
        NetworkCapabilities capabilities = active == null
                ? null : connectivityManager.getNetworkCapabilities(active);
        if (capabilities == null) {
            networkValue.setText("Offline");
            networkDetail.setText("No active network connection");
            return;
        }

        String transport;
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            transport = "Wi-Fi";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            transport = "Mobile data";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            transport = "Ethernet";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            transport = "VPN";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) {
            transport = "Bluetooth";
        } else {
            transport = "Connected";
        }

        boolean hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean validated = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        String status = validated ? "Internet available"
                : hasInternet ? "Connected, internet not verified" : "Local connection";
        String metered = connectivityManager.isActiveNetworkMetered() ? "Metered" : "Unmetered";
        networkValue.setText(transport);
        networkDetail.setText(status + "  \u00b7  " + metered);
    }

    private void updateBattery(Intent intent) {
        if (intent == null) {
            batteryValue.setText("Unavailable");
            batteryDetail.setText("Battery information could not be read");
            return;
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            batteryValue.setText("Unavailable");
            batteryDetail.setText("Battery level is not reported by this device");
            return;
        }

        int percent = Math.round(level * 100f / scale);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        String state;
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) {
            state = "Charging";
        } else if (status == BatteryManager.BATTERY_STATUS_FULL) {
            state = "Fully charged";
        } else {
            state = "On battery";
        }
        int health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);
        String healthLabel = health == BatteryManager.BATTERY_HEALTH_OVERHEAT
                ? "  \u00b7  Battery temperature is high" : "";
        batteryValue.setText(percent + "%  \u00b7  " + state);
        batteryDetail.setText("Battery status" + healthLabel);
    }

    private String formatBytes(long bytes) {
        if (bytes < 0) {
            return "Unavailable";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = {"KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = -1;
        do {
            value /= 1024.0;
            unit++;
        } while (value >= 1024 && unit < units.length - 1);
        return String.format(Locale.getDefault(), "%.1f %s", value, units[unit]);
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(background(COLOR_CARD, 18));
        card.setElevation(dp(2));
        return card;
    }

    private void addCard(LinearLayout parent, LinearLayout card) {
        parent.addView(card, margins(0, 0, 0, 12));
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable background(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams margins(int left, int top, int right, int bottom) {
        return margins(left, top, right, bottom, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams margins(
            int left, int top, int right, int bottom, int width, int height) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
