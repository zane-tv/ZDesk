package io.github.lengsukq.opaldesk.daemon.stream;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.StatFs;
import android.view.Display;

import io.github.lengsukq.opaldesk.daemon.platform.AndroidServices;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Collects static and dynamic Android hardware & system specifications for
 * {@link OpalCastProtocol#TYPE_DEVICE_STATE} ({@code 0x10}) without requiring root privileges.
 *
 * <p>Static hardware identity is cached once at construction time; dynamic telemetry
 * (RAM, {@code /data} storage, battery level/temperature/charging state) is refreshed at most
 * once every {@value #DYNAMIC_REFRESH_INTERVAL_MS} ms so frequent {@code pushDeviceState} calls
 * stay allocation-light and never block the streaming thread.
 */
public final class DeviceSpecsCollector {
    public static final long DYNAMIC_REFRESH_INTERVAL_MS = 5_000L;
    private static final long BYTES_PER_MB = 1024L * 1024L;
    private static final long DUMPSYS_TIMEOUT_MS = 1_500L;

    /**
     * Immutable wire snapshot serialized as the optional nested {@code "specs"} object inside
     * {@code TYPE_DEVICE_STATE (0x10)}.
     */
    public static final class DeviceSpecs {
        public final String manufacturer;
        public final String model;
        public final String brand;
        public final String soc;
        public final String hardware;
        public final String abi;
        public final int cpuCores;
        public final String androidRelease;
        public final int androidSdk;
        public final long ramTotalMb;
        public final long ramAvailMb;
        public final long storageTotalMb;
        public final long storageAvailMb;
        public final int screenWidth;
        public final int screenHeight;
        public final int screenRefreshHz;
        public final double batteryTempC;
        public final boolean batteryCharging;

        public DeviceSpecs(
                String manufacturer,
                String model,
                String brand,
                String soc,
                String hardware,
                String abi,
                int cpuCores,
                String androidRelease,
                int androidSdk,
                long ramTotalMb,
                long ramAvailMb,
                long storageTotalMb,
                long storageAvailMb,
                int screenWidth,
                int screenHeight,
                int screenRefreshHz,
                double batteryTempC,
                boolean batteryCharging) {
            this.manufacturer = safeTrim(manufacturer);
            this.model = safeTrim(model);
            this.brand = safeTrim(brand);
            this.soc = safeTrim(soc);
            this.hardware = safeTrim(hardware);
            this.abi = safeTrim(abi);
            this.cpuCores = Math.max(0, cpuCores);
            this.androidRelease = safeTrim(androidRelease);
            this.androidSdk = Math.max(0, androidSdk);
            this.ramTotalMb = Math.max(0L, ramTotalMb);
            this.ramAvailMb = clampAvail(ramAvailMb, this.ramTotalMb);
            this.storageTotalMb = Math.max(0L, storageTotalMb);
            this.storageAvailMb = clampAvail(storageAvailMb, this.storageTotalMb);
            this.screenWidth = Math.max(0, screenWidth);
            this.screenHeight = Math.max(0, screenHeight);
            this.screenRefreshHz = Math.max(0, screenRefreshHz);
            this.batteryTempC = normalizeTempC(batteryTempC);
            this.batteryCharging = batteryCharging;
        }

        public String toJsonObjectString() {
            return new SimpleJson.ObjectBuilder()
                    .put("manufacturer", manufacturer)
                    .put("model", model)
                    .put("brand", brand)
                    .put("soc", soc)
                    .put("hardware", hardware)
                    .put("abi", abi)
                    .put("cpuCores", cpuCores)
                    .put("androidRelease", androidRelease)
                    .put("androidSdk", androidSdk)
                    .put("ramTotalMb", ramTotalMb)
                    .put("ramAvailMb", ramAvailMb)
                    .put("storageTotalMb", storageTotalMb)
                    .put("storageAvailMb", storageAvailMb)
                    .put("screenWidth", screenWidth)
                    .put("screenHeight", screenHeight)
                    .put("screenRefreshHz", screenRefreshHz)
                    .put("batteryTempC", batteryTempC)
                    .put("batteryCharging", batteryCharging)
                    .build();
        }

        public static DeviceSpecs fromJson(SimpleJson.JsonObjectView obj) {
            if (obj == null) return null;
            return new DeviceSpecs(
                    obj.getString("manufacturer", ""),
                    obj.getString("model", ""),
                    obj.getString("brand", ""),
                    obj.getString("soc", ""),
                    obj.getString("hardware", ""),
                    obj.getString("abi", ""),
                    obj.getInt("cpuCores", 0),
                    obj.getString("androidRelease", ""),
                    obj.getInt("androidSdk", 0),
                    obj.getLong("ramTotalMb", 0L),
                    obj.getLong("ramAvailMb", 0L),
                    obj.getLong("storageTotalMb", 0L),
                    obj.getLong("storageAvailMb", 0L),
                    obj.getInt("screenWidth", 0),
                    obj.getInt("screenHeight", 0),
                    obj.getInt("screenRefreshHz", 0),
                    obj.getDouble("batteryTempC", 0.0),
                    obj.getBoolean("batteryCharging", false));
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DeviceSpecs)) return false;
            DeviceSpecs that = (DeviceSpecs) o;
            return cpuCores == that.cpuCores
                    && androidSdk == that.androidSdk
                    && ramTotalMb == that.ramTotalMb
                    && ramAvailMb == that.ramAvailMb
                    && storageTotalMb == that.storageTotalMb
                    && storageAvailMb == that.storageAvailMb
                    && screenWidth == that.screenWidth
                    && screenHeight == that.screenHeight
                    && screenRefreshHz == that.screenRefreshHz
                    && Double.compare(that.batteryTempC, batteryTempC) == 0
                    && batteryCharging == that.batteryCharging
                    && Objects.equals(manufacturer, that.manufacturer)
                    && Objects.equals(model, that.model)
                    && Objects.equals(brand, that.brand)
                    && Objects.equals(soc, that.soc)
                    && Objects.equals(hardware, that.hardware)
                    && Objects.equals(abi, that.abi)
                    && Objects.equals(androidRelease, that.androidRelease);
        }

        @Override
        public int hashCode() {
            return Objects.hash(
                    manufacturer, model, brand, soc, hardware, abi, cpuCores,
                    androidRelease, androidSdk, ramTotalMb, ramAvailMb,
                    storageTotalMb, storageAvailMb, screenWidth, screenHeight,
                    screenRefreshHz, batteryTempC, batteryCharging);
        }
    }

    /** Combined dynamic + static telemetry returned to {@link OpalCastCompositorBridge}. */
    public static final class Snapshot {
        public final DeviceSpecs specs;
        /** Live battery percentage {@code 0..100}, or {@code -1} when unavailable. */
        public final int batteryPct;

        public Snapshot(DeviceSpecs specs, int batteryPct) {
            this.specs = specs;
            this.batteryPct = (batteryPct >= 0 && batteryPct <= 100) ? batteryPct : -1;
        }
    }

    /** Package-private immutable static identity cached once per collector instance. */
    static final class StaticInfo {
        final String manufacturer;
        final String model;
        final String brand;
        final String soc;
        final String hardware;
        final String abi;
        final int cpuCores;
        final String androidRelease;
        final int androidSdk;
        final int screenWidth;
        final int screenHeight;
        final int screenRefreshHz;

        StaticInfo(
                String manufacturer, String model, String brand, String soc, String hardware,
                String abi, int cpuCores, String androidRelease, int androidSdk,
                int screenWidth, int screenHeight, int screenRefreshHz) {
            this.manufacturer = safeTrim(manufacturer);
            this.model = safeTrim(model);
            this.brand = safeTrim(brand);
            this.soc = safeTrim(soc);
            this.hardware = safeTrim(hardware);
            this.abi = safeTrim(abi);
            this.cpuCores = Math.max(0, cpuCores);
            this.androidRelease = safeTrim(androidRelease);
            this.androidSdk = Math.max(0, androidSdk);
            this.screenWidth = Math.max(0, screenWidth);
            this.screenHeight = Math.max(0, screenHeight);
            this.screenRefreshHz = Math.max(0, screenRefreshHz);
        }
    }

    /** Package-private mutable-free dynamic telemetry slice refreshed every 5s. */
    static final class DynamicInfo {
        final long ramTotalMb;
        final long ramAvailMb;
        final long storageTotalMb;
        final long storageAvailMb;
        final int batteryPct;
        final double batteryTempC;
        final boolean batteryCharging;

        DynamicInfo(
                long ramTotalMb, long ramAvailMb,
                long storageTotalMb, long storageAvailMb,
                int batteryPct, double batteryTempC, boolean batteryCharging) {
            this.ramTotalMb = Math.max(0L, ramTotalMb);
            this.ramAvailMb = clampAvail(ramAvailMb, this.ramTotalMb);
            this.storageTotalMb = Math.max(0L, storageTotalMb);
            this.storageAvailMb = clampAvail(storageAvailMb, this.storageTotalMb);
            this.batteryPct = (batteryPct >= 0 && batteryPct <= 100) ? batteryPct : -1;
            this.batteryTempC = normalizeTempC(batteryTempC);
            this.batteryCharging = batteryCharging;
        }
    }

    /** Pure-Java parsed battery snapshot from sysfs, broadcast intent, or {@code dumpsys battery}. */
    static final class BatteryReading {
        final int levelPct; // -1 if unknown
        final double tempC; // 0.0 if unknown
        final boolean charging;
        final boolean hasTemp;

        BatteryReading(int levelPct, double tempC, boolean charging, boolean hasTemp) {
            this.levelPct = (levelPct >= 0 && levelPct <= 100) ? levelPct : -1;
            this.tempC = hasTemp ? normalizeTempC(tempC) : 0.0;
            this.charging = charging;
            this.hasTemp = hasTemp;
        }
    }

    private final StaticInfo staticInfo;
    private final LongSupplier clockMs;
    private final Supplier<DynamicInfo> dynamicSupplier;
    private final Object lock = new Object();
    private long lastDynamicRefreshMs = Long.MIN_VALUE;
    private Snapshot cachedSnapshot;

    public DeviceSpecsCollector(AndroidServices services) {
        this(readStaticInfo(services), System::currentTimeMillis, () -> readDynamicInfo(services));
    }

    /** Package-private constructor for deterministic JVM unit tests. */
    DeviceSpecsCollector(StaticInfo staticInfo, LongSupplier clockMs, Supplier<DynamicInfo> dynamicSupplier) {
        this.staticInfo = Objects.requireNonNull(staticInfo, "staticInfo");
        this.clockMs = Objects.requireNonNull(clockMs, "clockMs");
        this.dynamicSupplier = Objects.requireNonNull(dynamicSupplier, "dynamicSupplier");
    }

    public DeviceSpecs collect() {
        return collectSnapshot().specs;
    }

    public Snapshot collectSnapshot() {
        synchronized (lock) {
            long now = clockMs.getAsLong();
            if (cachedSnapshot == null
                    || lastDynamicRefreshMs == Long.MIN_VALUE
                    || (now - lastDynamicRefreshMs) >= DYNAMIC_REFRESH_INTERVAL_MS
                    || now < lastDynamicRefreshMs) {
                DynamicInfo dyn = dynamicSupplier.get();
                if (dyn == null) {
                    dyn = new DynamicInfo(0L, 0L, 0L, 0L, -1, 0.0, false);
                }
                DeviceSpecs specs = new DeviceSpecs(
                        staticInfo.manufacturer,
                        staticInfo.model,
                        staticInfo.brand,
                        staticInfo.soc,
                        staticInfo.hardware,
                        staticInfo.abi,
                        staticInfo.cpuCores,
                        staticInfo.androidRelease,
                        staticInfo.androidSdk,
                        dyn.ramTotalMb,
                        dyn.ramAvailMb,
                        dyn.storageTotalMb,
                        dyn.storageAvailMb,
                        staticInfo.screenWidth,
                        staticInfo.screenHeight,
                        staticInfo.screenRefreshHz,
                        dyn.batteryTempC,
                        dyn.batteryCharging);
                cachedSnapshot = new Snapshot(specs, dyn.batteryPct);
                lastDynamicRefreshMs = now;
            }
            return cachedSnapshot;
        }
    }

    // ---- Static hardware inspection (cached once) ----

    private static StaticInfo readStaticInfo(AndroidServices services) {
        String manufacturer = safeBuildString(() -> Build.MANUFACTURER);
        String model = safeBuildString(() -> Build.MODEL);
        String brand = safeBuildString(() -> Build.BRAND);
        String hardware = safeBuildString(() -> Build.HARDWARE);
        String androidRelease = safeBuildString(() -> Build.VERSION.RELEASE);
        int androidSdk = safeBuildSdkInt();
        String abi = readPrimaryAbi();
        int cpuCores = Math.max(1, Runtime.getRuntime().availableProcessors());
        String soc = resolveSocModel(
                readBuildSocModelReflective(androidSdk),
                readSystemProperty("ro.soc.model"),
                readSystemProperty("ro.hardware.chipname"),
                readSystemProperty("ro.board.platform"),
                readSystemProperty("ro.mediatek.platform"),
                hardware);
        int[] display = readPrimaryDisplaySpecs(services);
        return new StaticInfo(
                manufacturer, model, brand, soc, hardware, abi, cpuCores,
                androidRelease, androidSdk, display[0], display[1], display[2]);
    }

    private static String safeBuildString(Supplier<String> supplier) {
        try {
            return safeTrim(supplier.get());
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static int safeBuildSdkInt() {
        try {
            return Math.max(0, Build.VERSION.SDK_INT);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static String readPrimaryAbi() {
        try {
            String[] abis = Build.SUPPORTED_ABIS;
            if (abis != null && abis.length > 0 && abis[0] != null && !abis[0].trim().isEmpty()) {
                return abis[0].trim();
            }
        } catch (Throwable ignored) {
        }
        String arch = System.getProperty("os.arch");
        return safeTrim(arch);
    }

    private static String readBuildSocModelReflective(int sdkInt) {
        if (sdkInt < 31) return "";
        try {
            Field f = Build.class.getField("SOC_MODEL");
            Object v = f.get(null);
            return (v instanceof String) ? safeTrim((String) v) : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String readSystemProperty(String key) {
        if (key == null || key.isEmpty()) return "";
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            Object val = get.invoke(null, key, "");
            return (val instanceof String) ? safeTrim((String) val) : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    static String resolveSocModel(String... candidates) {
        if (candidates == null) return "";
        for (String raw : candidates) {
            String s = safeTrim(raw);
            if (!s.isEmpty() && !"unknown".equalsIgnoreCase(s) && !"default".equalsIgnoreCase(s)) {
                return s;
            }
        }
        return "";
    }

    private static int[] readPrimaryDisplaySpecs(AndroidServices services) {
        int w = 0;
        int h = 0;
        int hz = 0;
        if (services == null) {
            return new int[]{0, 0, 0};
        }
        try {
            DisplayManager dm = services.displayManager;
            Display d0 = (dm != null) ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
            if (d0 != null) {
                Display.Mode mode = d0.getMode();
                if (mode != null) {
                    w = mode.getPhysicalWidth();
                    h = mode.getPhysicalHeight();
                    float modeHz = mode.getRefreshRate();
                    if (modeHz > 1f) {
                        hz = Math.round(modeHz);
                    }
                }
                if (hz <= 0) {
                    float dispHz = d0.getRefreshRate();
                    if (dispHz > 1f) {
                        hz = Math.round(dispHz);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (w <= 0 || h <= 0) {
            try {
                int[] metrics = services.getPrimaryDisplayMetrics();
                if (metrics != null && metrics.length >= 2) {
                    if (w <= 0) w = metrics[0];
                    if (h <= 0) h = metrics[1];
                }
            } catch (Throwable ignored) {
            }
        }
        if (hz <= 0) {
            try {
                hz = Math.round(services.getDisplayRefreshRate(Display.DEFAULT_DISPLAY));
            } catch (Throwable ignored) {
            }
        }
        return new int[]{Math.max(0, w), Math.max(0, h), Math.max(0, hz)};
    }

    // ---- Dynamic telemetry inspection (throttled every 5s) ----

    private static DynamicInfo readDynamicInfo(AndroidServices services) {
        long[] ramMb = readRamMbFromProcMeminfo();
        long[] storageMb = readStorageMb("/data");
        BatteryReading battery = readBattery(services);
        return new DynamicInfo(
                ramMb[0], ramMb[1],
                storageMb[0], storageMb[1],
                battery.levelPct, battery.tempC, battery.charging);
    }

    private static long[] readRamMbFromProcMeminfo() {
        String content = readSmallTextFile("/proc/meminfo", 4096);
        return parseProcMemInfoMb(content);
    }

    /**
     * Parses {@code /proc/meminfo} into {@code [ramTotalMb, ramAvailMb]}.
     * Falls back to {@code MemFree + Buffers + Cached} when {@code MemAvailable} is absent.
     */
    static long[] parseProcMemInfoMb(String meminfoText) {
        if (meminfoText == null || meminfoText.isEmpty()) {
            return new long[]{0L, 0L};
        }
        long memTotalKb = -1L;
        long memAvailKb = -1L;
        long memFreeKb = 0L;
        long buffersKb = 0L;
        long cachedKb = 0L;
        for (String rawLine : meminfoText.split("\n")) {
            String line = rawLine.trim();
            if (line.startsWith("MemTotal:")) {
                memTotalKb = parseLeadingLong(line.substring("MemTotal:".length()));
            } else if (line.startsWith("MemAvailable:")) {
                memAvailKb = parseLeadingLong(line.substring("MemAvailable:".length()));
            } else if (line.startsWith("MemFree:")) {
                long v = parseLeadingLong(line.substring("MemFree:".length()));
                if (v >= 0L) memFreeKb = v;
            } else if (line.startsWith("Buffers:")) {
                long v = parseLeadingLong(line.substring("Buffers:".length()));
                if (v >= 0L) buffersKb = v;
            } else if (line.startsWith("Cached:")) {
                long v = parseLeadingLong(line.substring("Cached:".length()));
                if (v >= 0L) cachedKb = v;
            }
        }
        if (memTotalKb <= 0L) {
            return new long[]{0L, 0L};
        }
        if (memAvailKb < 0L) {
            memAvailKb = memFreeKb + buffersKb + cachedKb;
        }
        long totalMb = memTotalKb / 1024L;
        long availMb = clampAvail(memAvailKb / 1024L, totalMb);
        return new long[]{totalMb, availMb};
    }

    private static long[] readStorageMb(String path) {
        try {
            StatFs statFs = new StatFs(path);
            long totalMb = statFs.getTotalBytes() / BYTES_PER_MB;
            long availMb = clampAvail(statFs.getAvailableBytes() / BYTES_PER_MB, totalMb);
            return new long[]{Math.max(0L, totalMb), availMb};
        } catch (Throwable ignored) {
            return new long[]{0L, 0L};
        }
    }

    private static BatteryReading readBattery(AndroidServices services) {
        // 1. Sticky ACTION_BATTERY_CHANGED broadcast via Android Context (works rootless on Android 11-16)
        BatteryReading fromIntent = readBatteryFromStickyIntent(services);
        if (fromIntent != null && fromIntent.levelPct >= 0 && fromIntent.hasTemp) {
            return fromIntent;
        }

        // 2. Direct sysfs read (zero-fork when permitted)
        BatteryReading fromSysfs = readBatteryFromSysfs();
        BatteryReading merged = mergeBatteryReadings(fromIntent, fromSysfs);
        if (merged != null && merged.levelPct >= 0 && merged.hasTemp) {
            return merged;
        }

        // 3. Fallback: dumpsys battery (throttled to <= once every 5s)
        BatteryReading fromDumpsys = readBatteryFromDumpsys();
        BatteryReading finalReading = mergeBatteryReadings(merged, fromDumpsys);
        return finalReading != null ? finalReading : new BatteryReading(-1, 0.0, false, false);
    }

    private static BatteryReading readBatteryFromStickyIntent(AndroidServices services) {
        if (services == null) return null;
        Context ctx = (services.context != null) ? services.context : services.systemContext;
        if (ctx == null) return null;
        try {
            Intent intent = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent == null) return null;
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = (level >= 0 && scale > 0) ? Math.max(0, Math.min(100, Math.round((level * 100f) / scale))) : -1;
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL
                    || plugged != 0;
            int tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
            boolean hasTemp = tempRaw != Integer.MIN_VALUE && tempRaw > -500 && tempRaw < 1500;
            double tempC = hasTemp ? normalizeTempC(tempRaw / 10.0) : 0.0;
            return new BatteryReading(pct, tempC, charging, hasTemp);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static BatteryReading readBatteryFromSysfs() {
        String tempRaw = readSmallTextFile("/sys/class/power_supply/battery/temp", 64);
        if (tempRaw.isEmpty()) {
            tempRaw = readSmallTextFile("/sys/class/power_supply/bms/temp", 64);
        }
        Double tempC = parseBatteryTempC(tempRaw);
        String capRaw = readSmallTextFile("/sys/class/power_supply/battery/capacity", 64);
        long capVal = parseLeadingLong(capRaw);
        int pct = (capVal >= 0L && capVal <= 100L) ? (int) capVal : -1;
        String statusRaw = readSmallTextFile("/sys/class/power_supply/battery/status", 64).trim();
        boolean charging = "Charging".equalsIgnoreCase(statusRaw) || "Full".equalsIgnoreCase(statusRaw);
        if (pct < 0 && tempC == null && statusRaw.isEmpty()) {
            return null;
        }
        return new BatteryReading(pct, tempC != null ? tempC : 0.0, charging, tempC != null);
    }

    private static BatteryReading readBatteryFromDumpsys() {
        Process proc = null;
        try {
            proc = new ProcessBuilder("dumpsys", "battery").redirectErrorStream(true).start();
            StringBuilder sb = new StringBuilder(512);
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null && sb.length() < 4096) {
                    sb.append(line).append('\n');
                }
            }
            if (!proc.waitFor(DUMPSYS_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly();
                return null;
            }
            return parseDumpsysBattery(sb.toString());
        } catch (Throwable ignored) {
            if (proc != null) {
                try { proc.destroyForcibly(); } catch (Throwable ignoreDestroy) {}
            }
            return null;
        }
    }

    /**
     * Parses sysfs battery temperature text (usually tenths of °C such as {@code "342"} -> {@code 34.2},
     * or millidegrees such as {@code "34200"} -> {@code 34.2}). Returns {@code null} when invalid.
     */
    static Double parseBatteryTempC(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            long val = Long.parseLong(raw.trim());
            double celsius;
            if (Math.abs(val) >= 1000L) {
                celsius = val / 1000.0;
            } else {
                celsius = val / 10.0;
            }
            if (celsius < -40.0 || celsius > 120.0) return null;
            return normalizeTempC(celsius);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /** Parses {@code dumpsys battery} text into a {@link BatteryReading}. */
    static BatteryReading parseDumpsysBattery(String text) {
        if (text == null || text.isEmpty()) return null;
        int level = -1;
        int scale = 100;
        boolean hasTemp = false;
        double tempC = 0.0;
        boolean charging = false;
        for (String rawLine : text.split("\n")) {
            String line = rawLine.trim();
            int colon = line.indexOf(':');
            if (colon <= 0) continue;
            String key = line.substring(0, colon).trim().toLowerCase(Locale.US);
            String val = line.substring(colon + 1).trim();
            switch (key) {
                case "level": {
                    long parsed = parseLeadingLong(val);
                    if (parsed >= 0L) level = (int) parsed;
                    break;
                }
                case "scale": {
                    long parsed = parseLeadingLong(val);
                    if (parsed > 0L) scale = (int) parsed;
                    break;
                }
                case "temperature": {
                    Double parsed = parseBatteryTempC(val);
                    if (parsed != null) {
                        tempC = parsed;
                        hasTemp = true;
                    }
                    break;
                }
                case "status": {
                    // BatteryManager.BATTERY_STATUS_CHARGING = 2, BATTERY_STATUS_FULL = 5
                    long parsed = parseLeadingLong(val);
                    if (parsed == 2L || parsed == 5L) charging = true;
                    break;
                }
                case "ac powered":
                case "usb powered":
                case "wireless powered":
                case "dock powered": {
                    if ("true".equalsIgnoreCase(val)) charging = true;
                    break;
                }
                default:
                    break;
            }
        }
        int pct = (level >= 0 && scale > 0) ? Math.max(0, Math.min(100, Math.round((level * 100f) / scale))) : -1;
        if (pct < 0 && !hasTemp && !charging) return null;
        return new BatteryReading(pct, tempC, charging, hasTemp);
    }

    private static BatteryReading mergeBatteryReadings(BatteryReading primary, BatteryReading fallback) {
        if (primary == null) return fallback;
        if (fallback == null) return primary;
        int pct = (primary.levelPct >= 0) ? primary.levelPct : fallback.levelPct;
        boolean hasTemp = primary.hasTemp || fallback.hasTemp;
        double tempC = primary.hasTemp ? primary.tempC : fallback.tempC;
        boolean charging = primary.charging || fallback.charging;
        return new BatteryReading(pct, tempC, charging, hasTemp);
    }

    private static String readSmallTextFile(String path, int maxChars) {
        File file = new File(path);
        if (!file.isFile() || !file.canRead()) return "";
        StringBuilder sb = new StringBuilder(Math.min(maxChars, 256));
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            char[] buf = new char[256];
            int n;
            while ((n = br.read(buf)) > 0 && sb.length() < maxChars) {
                int take = Math.min(n, maxChars - sb.length());
                sb.append(buf, 0, take);
            }
        } catch (IOException | RuntimeException ignored) {
            return "";
        }
        return sb.toString();
    }

    private static long parseLeadingLong(String raw) {
        if (raw == null) return -1L;
        String s = raw.trim();
        if (s.isEmpty()) return -1L;
        int end = 0;
        if (s.charAt(0) == '-') end = 1;
        while (end < s.length() && Character.isDigit(s.charAt(end))) {
            end++;
        }
        if (end == 0 || (end == 1 && s.charAt(0) == '-')) return -1L;
        try {
            return Long.parseLong(s.substring(0, end));
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    private static long clampAvail(long avail, long total) {
        if (avail <= 0L) return 0L;
        return (total > 0L) ? Math.min(avail, total) : avail;
    }

    private static double normalizeTempC(double tempC) {
        if (!Double.isFinite(tempC) || tempC < -40.0 || tempC > 120.0) return 0.0;
        return Math.round(tempC * 10.0) / 10.0;
    }

    private static String safeTrim(String s) {
        return (s != null) ? s.trim() : "";
    }
}
