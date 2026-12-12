package io.github.lengsukq.opaldesk.daemon.stream;

import io.github.lengsukq.opaldesk.daemon.sink.DisplaySink;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DeviceSpecsCollectorTest {

    @Test
    public void parsesProcMeminfoWithMemAvailableAndLegacyFallback() {
        String modern = "MemTotal:       12582912 kB\n"
                + "MemFree:         1048576 kB\n"
                + "MemAvailable:    4935680 kB\n"
                + "Buffers:          262144 kB\n"
                + "Cached:          2097152 kB\n";
        assertArrayEquals(new long[]{12288L, 4820L}, DeviceSpecsCollector.parseProcMemInfoMb(modern));

        String legacy = "MemTotal:        6291456 kB\n"
                + "MemFree:          524288 kB\n"
                + "Buffers:          262144 kB\n"
                + "Cached:          1310720 kB\n";
        assertArrayEquals(new long[]{6144L, 2048L}, DeviceSpecsCollector.parseProcMemInfoMb(legacy));

        assertArrayEquals(new long[]{0L, 0L}, DeviceSpecsCollector.parseProcMemInfoMb(""));
        assertArrayEquals(new long[]{0L, 0L}, DeviceSpecsCollector.parseProcMemInfoMb(null));
    }

    @Test
    public void parsesSysfsBatteryTempAndDumpsysBatteryOutput() {
        assertEquals(34.2, DeviceSpecsCollector.parseBatteryTempC("342"), 0.001);
        assertEquals(34.2, DeviceSpecsCollector.parseBatteryTempC("34200"), 0.001);
        assertEquals(28.0, DeviceSpecsCollector.parseBatteryTempC("280\n"), 0.001);
        assertNull(DeviceSpecsCollector.parseBatteryTempC(""));
        assertNull(DeviceSpecsCollector.parseBatteryTempC("invalid"));
        assertNull(DeviceSpecsCollector.parseBatteryTempC("999999"));

        String dumpsysCharging = "Current Battery Service state:\n"
                + "  AC powered: false\n"
                + "  USB powered: true\n"
                + "  Wireless powered: false\n"
                + "  status: 2\n"
                + "  level: 82\n"
                + "  scale: 100\n"
                + "  temperature: 342\n";
        DeviceSpecsCollector.BatteryReading charging = DeviceSpecsCollector.parseDumpsysBattery(dumpsysCharging);
        assertNotNull(charging);
        assertEquals(82, charging.levelPct);
        assertEquals(34.2, charging.tempC, 0.001);
        assertTrue(charging.hasTemp);
        assertTrue(charging.charging);

        String dumpsysDischarging = "Current Battery Service state:\n"
                + "  AC powered: false\n"
                + "  USB powered: false\n"
                + "  status: 3\n"
                + "  level: 57\n"
                + "  scale: 100\n"
                + "  temperature: 295\n";
        DeviceSpecsCollector.BatteryReading discharging = DeviceSpecsCollector.parseDumpsysBattery(dumpsysDischarging);
        assertNotNull(discharging);
        assertEquals(57, discharging.levelPct);
        assertEquals(29.5, discharging.tempC, 0.001);
        assertFalse(discharging.charging);
    }

    @Test
    public void resolvesSocModelSkippingUnknownPlaceholders() {
        assertEquals("SM8450", DeviceSpecsCollector.resolveSocModel("", "unknown", "SM8450", "qcom"));
        assertEquals("taro", DeviceSpecsCollector.resolveSocModel(null, "UNKNOWN", "default", "taro"));
        assertEquals("", DeviceSpecsCollector.resolveSocModel("", "unknown"));
    }

    @Test
    public void throttlesDynamicRefreshToFiveSecondsAndCachesStaticInfo() {
        DeviceSpecsCollector.StaticInfo staticInfo = new DeviceSpecsCollector.StaticInfo(
                "OPPO", "PFEM10", "OPPO", "SM8450", "qcom", "arm64-v8a", 8, "16", 36, 1440, 3216, 120);
        AtomicLong clock = new AtomicLong(10_000L);
        AtomicInteger calls = new AtomicInteger(0);
        DeviceSpecsCollector collector = new DeviceSpecsCollector(staticInfo, clock::get, () -> {
            int n = calls.incrementAndGet();
            return new DeviceSpecsCollector.DynamicInfo(
                    12288L, 4820L - (n * 100L), 245760L, 132400L, 80 + n, 34.0 + (n * 0.2), n % 2 == 1);
        });

        DeviceSpecsCollector.Snapshot first = collector.collectSnapshot();
        assertEquals(1, calls.get());
        assertEquals(81, first.batteryPct);
        assertEquals(4720L, first.specs.ramAvailMb);
        assertEquals(34.2, first.specs.batteryTempC, 0.001);
        assertTrue(first.specs.batteryCharging);

        // Within 5s window -> must reuse cached snapshot without calling dynamic supplier
        clock.addAndGet(4_999L);
        DeviceSpecsCollector.Snapshot cached = collector.collectSnapshot();
        assertEquals(1, calls.get());
        assertEquals(first.specs, cached.specs);

        // At 5s boundary -> refreshes dynamic telemetry while preserving static fields
        clock.addAndGet(1L);
        DeviceSpecsCollector.Snapshot refreshed = collector.collectSnapshot();
        assertEquals(2, calls.get());
        assertEquals("OPPO", refreshed.specs.manufacturer);
        assertEquals("PFEM10", refreshed.specs.model);
        assertEquals(82, refreshed.batteryPct);
        assertEquals(4620L, refreshed.specs.ramAvailMb);
        assertEquals(34.4, refreshed.specs.batteryTempC, 0.001);
        assertFalse(refreshed.specs.batteryCharging);
    }

    @Test
    public void encodeDeviceStateIncludesSpecsObjectAndRemainsBackwardCompatibleWhenNull() {
        DeviceSpecsCollector.DeviceSpecs specs = new DeviceSpecsCollector.DeviceSpecs(
                "OPPO", "PFEM10", "OPPO", "SM8450", "qcom", "arm64-v8a",
                8, "16", 36, 12288L, 4820L, 245760L, 132400L,
                1440, 3216, 120, 34.2, true);
        OpalCastProtocol.DeviceState withSpecs = new OpalCastProtocol.DeviceState(
                "PFEM10", DisplaySink.SINK_REMOTE_WIFI, 0,
                1920, 1080, 240, 60.0, 0, 12000, 82, false, true,
                1, false, 460, "DEX", "", "",
                Collections.emptyList(), Collections.emptyList(), "",
                "", "", specs);
        SimpleJson.JsonObjectView obj = SimpleJson.parseObject(
                new String(OpalCastProtocol.encodeDeviceState(withSpecs), StandardCharsets.UTF_8));
        assertEquals(82, obj.getInt("batteryPct", -1));
        SimpleJson.JsonObjectView specsObj = obj.getObject("specs");
        assertNotNull("specs JSON object must be present when populated", specsObj);
        assertEquals("OPPO", specsObj.getString("manufacturer", ""));
        assertEquals("PFEM10", specsObj.getString("model", ""));
        assertEquals("OPPO", specsObj.getString("brand", ""));
        assertEquals("SM8450", specsObj.getString("soc", ""));
        assertEquals("qcom", specsObj.getString("hardware", ""));
        assertEquals("arm64-v8a", specsObj.getString("abi", ""));
        assertEquals(8, specsObj.getInt("cpuCores", 0));
        assertEquals("16", specsObj.getString("androidRelease", ""));
        assertEquals(36, specsObj.getInt("androidSdk", 0));
        assertEquals(12288L, specsObj.getLong("ramTotalMb", 0L));
        assertEquals(4820L, specsObj.getLong("ramAvailMb", 0L));
        assertEquals(245760L, specsObj.getLong("storageTotalMb", 0L));
        assertEquals(132400L, specsObj.getLong("storageAvailMb", 0L));
        assertEquals(1440, specsObj.getInt("screenWidth", 0));
        assertEquals(3216, specsObj.getInt("screenHeight", 0));
        assertEquals(120, specsObj.getInt("screenRefreshHz", 0));
        assertEquals(34.2, specsObj.getDouble("batteryTempC", 0.0), 0.001);
        assertTrue(specsObj.getBoolean("batteryCharging", false));
        assertEquals(specs, DeviceSpecsCollector.DeviceSpecs.fromJson(specsObj));

        // Legacy constructor without specs omits the optional "specs" key
        OpalCastProtocol.DeviceState withoutSpecs = new OpalCastProtocol.DeviceState(
                "Pixel 9", DisplaySink.SINK_REMOTE_WIFI, 0,
                1920, 1080, 240, 60.0, 0, 12000, 95, false, true);
        SimpleJson.JsonObjectView legacyObj = SimpleJson.parseObject(
                new String(OpalCastProtocol.encodeDeviceState(withoutSpecs), StandardCharsets.UTF_8));
        assertFalse("Legacy DeviceState without specs should omit specs key", legacyObj.has("specs"));
        assertEquals(95, legacyObj.getInt("batteryPct", -1));
    }
}
