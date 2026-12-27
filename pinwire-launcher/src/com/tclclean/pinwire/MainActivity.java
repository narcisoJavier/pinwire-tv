package com.tclclean.pinwire;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.tv.TvContract;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    static final int ICON_NONE = 0;
    static final int ICON_NETFLIX = 1;
    static final int ICON_YOUTUBE = 2;
    static final int ICON_BRAVE = 3;
    static final int ICON_LIVETV = 4;

    static final int ACTION_APP = 0;
    static final int ACTION_INPUTS = 1;
    static final int ACTION_TCL_SETTINGS = 2;
    static final int ACTION_ANDROID_SETTINGS = 3;
    static final int ACTION_ALL_APPS = 4;
    static final int ACTION_CLEAR_RAM = 5;

    private static final Set<String> SAFE_KEEP_PACKAGES = new HashSet<>(Arrays.asList(
            "com.tclclean.pinwire",
            "android",
            "com.android.systemui",
            "com.tcl.tv",
            "com.tcl.tvinput",
            "com.tcl.settings",
            "com.tcl.system.server",
            "com.tcl.tcl_bt_rcu_service",
            "com.tcl.autopair",
            "com.tcl.keyhelp",
            "com.tcl.providers.config",
            "com.tcl.xian.StartandroidService",
            "com.tvos",
            "com.android.bluetooth",
            "com.android.tv.settings",
            "com.google.android.inputmethod.latin",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.tv.assistant",
            "com.google.android.tv.remote.service"
    ));

    static final class Entry {
        final String index;
        final String title;
        final String subtitle;
        final String pkg;
        final ComponentName component;
        final boolean isSystemDividerAbove;
        final int actionKind; // 0=normal app, 1=inputs, 2=tcl settings, 3=android settings
        final int iconKind;
        final int accentColor;
        final int ribbonTopColor;

        Entry(String index, String title, String subtitle, String pkg,
              ComponentName component, boolean isSystemDividerAbove, int actionKind,
              int iconKind, int accentColor, int ribbonTopColor) {
            this.index = index;
            this.title = title;
            this.subtitle = subtitle;
            this.pkg = pkg;
            this.component = component;
            this.isSystemDividerAbove = isSystemDividerAbove;
            this.actionKind = actionKind;
            this.iconKind = iconKind;
            this.accentColor = accentColor;
            this.ribbonTopColor = ribbonTopColor;
        }
    }

    private static final String[] BROWSER_CANDIDATES = new String[] {
            "com.phlox.tvwebbrowser",
            "com.brave.browser",
            "com.brave.browser_beta",
            "com.brave.browser_nightly"
    };

    private static final String[] LIVETV_CANDIDATES = new String[] {
            "com.m3u.smartphone",
            "com.m3u.androidApp",
            "com.m3u.android",
            "com.realoxy.m3u",
            "com.owntv.app",
            "com.ahxn00.owntv"
    };

    private PinwireView pinwireView;
    private boolean receiverRegistered = false;
    private boolean clearingRam = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable resetRamLabelRunnable = new Runnable() {
        @Override
        public void run() {
            if (pinwireView != null) {
                pinwireView.setClearRamState("CLEAR RAM", 0);
            }
        }
    };

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.US);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEE dd MMM", Locale.US);

    private final BroadcastReceiver timeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window win = getWindow();
        win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applyImmersive();

        pinwireView = new PinwireView(this, buildDockEntries(), buildTopBarEntries(), new PinwireView.Host() {
            @Override
            public void onLaunchEntry(Entry entry) {
                launchEntry(entry);
            }

            @Override
            public List<Entry> onLoadAllApps() {
                return loadAllApps();
            }

            @Override
            public void onClearRam() {
                clearBackgroundRam();
            }
        });
        setContentView(pinwireView);
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_TIME_TICK);
            filter.addAction(Intent.ACTION_TIME_CHANGED);
            filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            registerReceiver(timeReceiver, filter);
            receiverRegistered = true;
        }
        pinwireView.setEntries(buildDockEntries(), buildTopBarEntries());
        refreshStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mainHandler.removeCallbacks(resetRamLabelRunnable);
        if (receiverRegistered) {
            try {
                unregisterReceiver(timeReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            receiverRegistered = false;
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (pinwireView != null) {
            pinwireView.closeOverlay();
            refreshStatus();
        }
    }

    @Override
    public void onBackPressed() {
        if (pinwireView != null && pinwireView.isOverlayOpen()) {
            pinwireView.closeOverlay();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (pinwireView != null && pinwireView.handleKeyEvent(event)) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void applyImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }

    private List<Entry> buildDockEntries() {
        List<Entry> list = new ArrayList<>();
        String browserPkg = resolveFirstInstalled(BROWSER_CANDIDATES, "com.phlox.tvwebbrowser");
        boolean isTvBro = "com.phlox.tvwebbrowser".equals(browserPkg);

        list.add(new Entry("01", "Netflix", "STREAMING",
                "com.netflix.ninja", null, false, 0,
                ICON_NETFLIX, 0xFFE50914, 0xFF780910));

        list.add(new Entry("02", "YouTube", "GOOGLE ACCOUNT",
                "com.google.android.youtube.tv", null, false, 0,
                ICON_YOUTUBE, 0xFFFF2424, 0xFF801313));

        list.add(new Entry("03", isTvBro ? "TV Bro" : "Brave",
                isTvBro ? "D-PAD AD-BLOCK WEB" : "AD-SHIELDED WEB",
                browserPkg, null, false, 0,
                ICON_BRAVE, isTvBro ? 0xFF3B82F6 : 0xFFFB542B, isTvBro ? 0xFF10376E : 0xFF862D10));

        String liveTvPkg = detectLiveTvPackage();
        if (liveTvPkg != null) {
            list.add(new Entry("04", "Live TV", "WI-FI CHANNELS",
                    liveTvPkg, null, false, 0,
                    ICON_LIVETV, 0xFF16C79A, 0xFF0A594B));
        }
        return list;
    }

    private List<Entry> buildTopBarEntries() {
        List<Entry> top = new ArrayList<>();
        top.add(new Entry("•", "Apps", "OPEN ALL INSTALLED APPS",
                getPackageName(), null, false, ACTION_ALL_APPS,
                ICON_NONE, 0xFF9BA3AE, 0xFF1F232B));
        top.add(new Entry("•", "Clear RAM", "FREE BACKGROUND MEMORY",
                getPackageName(), null, false, ACTION_CLEAR_RAM,
                ICON_NONE, 0xFF16C79A, 0xFF0A594B));
        top.add(new Entry("A", "Inputs", "HDMI & LIVE TV",
                "com.tcl.tv", new ComponentName("com.tcl.tv", "com.tcl.tv.TVActivity"), true, ACTION_INPUTS,
                ICON_NONE, 0xFF8FA3BF, 0xFF1B2230));
        top.add(new Entry("B", "Settings", "PICTURE & AUDIO",
                "com.tcl.settings", new ComponentName("com.tcl.settings", "com.tcl.settings.MainActivity"), false, ACTION_TCL_SETTINGS,
                ICON_NONE, 0xFF9BA3AE, 0xFF1F232B));
        return top;
    }

    private void clearBackgroundRam() {
        if (clearingRam) return;
        clearingRam = true;
        mainHandler.removeCallbacks(resetRamLabelRunnable);
        pinwireView.setClearRamState("CLEARING\u2026", 1);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                long beforeMb = 0L;
                if (am != null) {
                    ActivityManager.MemoryInfo before = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(before);
                    beforeMb = before.availMem / (1024L * 1024L);

                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> apps = pm.getInstalledApplications(0);
                    if (apps != null) {
                        for (ApplicationInfo info : apps) {
                            String pkg = info.packageName;
                            if (pkg == null || SAFE_KEEP_PACKAGES.contains(pkg)
                                    || pkg.startsWith("com.android.networkstack")) {
                                continue;
                            }
                            try {
                                am.killBackgroundProcesses(pkg);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }

                System.gc();
                try {
                    Thread.sleep(350L);
                } catch (InterruptedException ignored) {
                }

                long afterMb = beforeMb;
                if (am != null) {
                    ActivityManager.MemoryInfo after = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(after);
                    afterMb = after.availMem / (1024L * 1024L);
                }
                final long deltaMb = Math.max(0L, afterMb - beforeMb);

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        clearingRam = false;
                        refreshStatus();
                        String msg = deltaMb > 0L ? ("FREED +" + deltaMb + " MB") : "RAM CLEAN";
                        if (pinwireView != null) {
                            pinwireView.setClearRamState(msg, 2);
                        }
                        mainHandler.postDelayed(resetRamLabelRunnable, 2500L);
                    }
                });
            }
        }).start();
    }

    private String resolveFirstInstalled(String[] candidates, String fallback) {
        PackageManager pm = getPackageManager();
        for (String candidate : candidates) {
            if (getLaunchIntent(pm, candidate) != null) {
                return candidate;
            }
        }
        return fallback;
    }

    private String detectLiveTvPackage() {
        PackageManager pm = getPackageManager();
        for (String candidate : LIVETV_CANDIDATES) {
            if (getLaunchIntent(pm, candidate) != null) {
                return candidate;
            }
        }
        String[] cats = new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER };
        for (String cat : cats) {
            Intent q = new Intent(Intent.ACTION_MAIN);
            q.addCategory(cat);
            List<ResolveInfo> resolved = pm.queryIntentActivities(q, 0);
            if (resolved == null) continue;
            for (ResolveInfo ri : resolved) {
                if (ri.activityInfo == null || ri.activityInfo.packageName == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg.startsWith("com.tcl.")) continue;
                String lower = pkg.toLowerCase(Locale.US);
                if (lower.contains("m3u") || lower.contains("owntv")) {
                    return pkg;
                }
            }
        }
        return null;
    }

    private List<Entry> loadAllApps() {
        PackageManager pm = getPackageManager();
        Set<String> seen = new HashSet<>();
        String self = getPackageName();
        List<Entry> out = new ArrayList<>();

        String[] categories = new String[] {
                Intent.CATEGORY_LEANBACK_LAUNCHER,
                Intent.CATEGORY_LAUNCHER
        };
        for (String cat : categories) {
            Intent q = new Intent(Intent.ACTION_MAIN);
            q.addCategory(cat);
            List<ResolveInfo> resolved = pm.queryIntentActivities(q, 0);
            if (resolved == null) continue;
            for (ResolveInfo ri : resolved) {
                if (ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(self) || seen.contains(pkg)) continue;
                seen.add(pkg);
                CharSequence labelCs = ri.loadLabel(pm);
                String label = labelCs != null ? labelCs.toString().trim() : pkg;
                if (label.isEmpty()) label = pkg;
                ComponentName cn = new ComponentName(pkg, ri.activityInfo.name);
                out.add(new Entry("", label.toUpperCase(Locale.US), pkg, pkg, cn, false, 0,
                        ICON_NONE, 0xFFFB542B, 0xFF1F232B));
            }
        }

        Collections.sort(out, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.title.compareToIgnoreCase(b.title);
            }
        });

        out.add(new Entry("+", "ANDROID SETTINGS", "com.android.tv.settings",
                "com.android.tv.settings", null, true, 3,
                ICON_NONE, 0xFF9BA3AE, 0xFF1F232B));

        List<Entry> numbered = new ArrayList<>(out.size());
        for (int i = 0; i < out.size(); i++) {
            Entry e = out.get(i);
            String idx = (e.actionKind == 3) ? "+" : String.format(Locale.US, "%02d", i + 1);
            numbered.add(new Entry(idx, e.title, e.subtitle, e.pkg, e.component,
                    e.isSystemDividerAbove, e.actionKind, e.iconKind, e.accentColor, e.ribbonTopColor));
        }
        return numbered;
    }

    private Intent getLaunchIntent(PackageManager pm, String pkg) {
        if (pkg == null) return null;
        Intent intent = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (intent == null) {
            intent = pm.getLaunchIntentForPackage(pkg);
        }
        return intent;
    }

    private void launchEntry(Entry entry) {
        PackageManager pm = getPackageManager();
        try {
            if (entry.actionKind == 1) {
                if (tryStartComponent(entry.component)) return;
                Intent fallback = getLaunchIntent(pm, "com.tcl.tv");
                if (fallback != null) {
                    startActivity(fallback);
                    return;
                }
                Intent tvIntent = new Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI);
                tvIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(tvIntent);
                return;
            }
            if (entry.actionKind == 2) {
                if (tryStartComponent(entry.component)) return;
                startActivity(new Intent(Settings.ACTION_SETTINGS));
                return;
            }
            if (entry.actionKind == 3) {
                Intent sys = new Intent(Settings.ACTION_SETTINGS);
                sys.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(sys);
                return;
            }
            if (entry.component != null && tryStartComponent(entry.component)) {
                return;
            }
            Intent intent = getLaunchIntent(pm, entry.pkg);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return;
            }
            Toast.makeText(this, entry.title + " not installed", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open " + entry.title, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean tryStartComponent(ComponentName cn) {
        if (cn == null) return false;
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setComponent(cn);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void refreshStatus() {
        Date now = new Date();
        String timeStr = timeFormat.format(now);
        String dateStr = dateFormat.format(now).toUpperCase(Locale.US);

        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        String ramLabel = "RAM --";
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            long availMb = mi.availMem / (1024L * 1024L);
            ramLabel = "RAM " + availMb + " MB FREE";
        }

        String dnsMode = Settings.Global.getString(getContentResolver(), "private_dns_mode");
        String dnsSpec = Settings.Global.getString(getContentResolver(), "private_dns_specifier");
        String dnsLabel;
        if ("hostname".equalsIgnoreCase(dnsMode) && dnsSpec != null && !dnsSpec.trim().isEmpty()) {
            String lower = dnsSpec.toLowerCase(Locale.US);
            if (lower.contains("adguard")) {
                dnsLabel = "ADGUARD";
            } else {
                dnsLabel = dnsSpec.split("\\.")[0].toUpperCase(Locale.US);
            }
        } else {
            dnsLabel = "DNS OFF";
        }

        String linkLabel = "OFFLINE";
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            Network active = cm.getActiveNetwork();
            if (active != null) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(active);
                if (caps != null) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                        linkLabel = "ETHERNET";
                    } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        linkLabel = "WIFI";
                    } else {
                        linkLabel = "ONLINE";
                    }
                }
            }
        }

        pinwireView.setStatus(timeStr, dateStr, dnsLabel + " \u00B7 " + ramLabel.replace(" FREE", "") + " \u00B7 APPS");
        // Unused variable suppression guard: linkLabel kept in refresh for future extensions
        if (linkLabel.isEmpty()) return;
    }
}
