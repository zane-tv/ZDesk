package io.github.lengsukq.opaldesk.widgets.data

import android.content.Context
import android.net.Uri
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class HourlyWeatherPoint(
    val hourLabel: String,
    val tempC: Int,
    val weatherCode: Int,
)

data class DailyWeatherPoint(
    val dayLabel: String,
    val weatherCode: Int,
    val maxC: Int,
    val minC: Int,
)

data class WeatherCityOption(
    val name: String,
    val admin: String,
    val latitude: Double,
    val longitude: Double,
)

data class WeatherSnapshot(
    val cityName: String,
    val temperatureC: Int,
    val apparentTempC: Int,
    val highC: Int,
    val lowC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val hourly: List<HourlyWeatherPoint>,
    val daily: List<DailyWeatherPoint>,
    val isLoading: Boolean = false,
    val isPlaceholder: Boolean = false,
    val updatedAtMs: Long = 0L,
    val failed: Boolean = false,
)

object WidgetWeatherRepository {
    private const val PREFS_NAME = "opaldesk_widget_weather"
    private const val KEY_CITY_NAME = "city_name"
    private const val KEY_CITY_ADMIN = "city_admin"
    private const val KEY_CITY_LAT = "city_lat"
    private const val KEY_CITY_LON = "city_lon"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L
    private const val HTTP_TIMEOUT_MS = 6_000

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isFetching = AtomicBoolean(false)
    private val initialized = AtomicBoolean(false)
    private val generation = AtomicLong(0)
    private val cityStates = ConcurrentHashMap<String, MutableStateFlow<WeatherSnapshot>>()
    private val cityLoading = ConcurrentHashMap.newKeySet<String>()

    fun emptySnapshot(isZh: Boolean): WeatherSnapshot = defaultPlaceholder(OpalLocalePolicy.isVietnamese())

    private fun cityKey(city: WeatherCityOption, isVi: Boolean): String =
        "${city.latitude},${city.longitude},${city.name},$isVi"

    fun observeCity(context: Context, city: WeatherCityOption): StateFlow<WeatherSnapshot> {
        val isVi = isContextVi(context)
        val key = cityKey(city, isVi)
        val flow = cityStates.computeIfAbsent(key) { MutableStateFlow(defaultPlaceholder(isVi).copy(cityName = city.name)) }
        refreshCity(context, city)
        return flow.asStateFlow()
    }

    fun refreshCity(context: Context, city: WeatherCityOption, force: Boolean = false) {
        val isVi = isContextVi(context)
        val key = cityKey(city, isVi)
        val flow = cityStates.computeIfAbsent(key) { MutableStateFlow(defaultPlaceholder(isVi).copy(cityName = city.name)) }
        if (!force && flow.value.updatedAtMs > 0 && System.currentTimeMillis() - flow.value.updatedAtMs < CACHE_TTL_MS) return
        if (!cityLoading.add(key)) return
        flow.value = flow.value.copy(isLoading = true, failed = false)
        scope.launch {
            try {
                val result = fetchOpenMeteoForecast(city, isVi)
                flow.value = result ?: flow.value.copy(isLoading = false, failed = true)
            } catch (_: Throwable) {
                flow.value = flow.value.copy(isLoading = false, failed = true)
            } finally { cityLoading.remove(key) }
        }
    }
    @Volatile
    private var lastSuccessMs: Long = 0L

    private val state = MutableStateFlow(defaultPlaceholder(isVi = isSystemVi()))

    fun popularCities(isZh: Boolean): List<WeatherCityOption> = if (OpalLocalePolicy.isVietnamese()) {
        listOf(
            WeatherCityOption("Hà Nội", "Việt Nam", 21.0285, 105.8542),
            WeatherCityOption("TP. Hồ Chí Minh", "Việt Nam", 10.8231, 106.6297),
            WeatherCityOption("Đà Nẵng", "Việt Nam", 16.0544, 108.2022),
            WeatherCityOption("Tokyo", "Nhật Bản", 35.6762, 139.6503),
            WeatherCityOption("San Francisco", "California", 37.7749, -122.4194),
            WeatherCityOption("London", "Vương quốc Anh", 51.5072, -0.1276),
        )
    } else {
        listOf(
            WeatherCityOption("San Francisco", "California", 37.7749, -122.4194),
            WeatherCityOption("New York", "New York", 40.7128, -74.0060),
            WeatherCityOption("London", "United Kingdom", 51.5072, -0.1276),
            WeatherCityOption("Tokyo", "Japan", 35.6762, 139.6503),
            WeatherCityOption("Ho Chi Minh City", "Vietnam", 10.8231, 106.6297),
            WeatherCityOption("Hanoi", "Vietnam", 21.0285, 105.8542),
        )
    }

    fun observe(context: Context): StateFlow<WeatherSnapshot> {
        val appCtx = context.applicationContext
        if (initialized.compareAndSet(false, true)) {
            val saved = loadSavedCity(appCtx)
            if (saved != null) {
                state.value = state.value.copy(cityName = saved.name)
            }
        }
        val stale = System.currentTimeMillis() - lastSuccessMs >= CACHE_TTL_MS
        if (state.value.isPlaceholder || stale) {
            refresh(appCtx, force = false)
        }
        return state.asStateFlow()
    }

    @Synchronized
    fun refresh(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        if (!force && !state.value.isPlaceholder && now - lastSuccessMs < CACHE_TTL_MS) return
        if (!isFetching.compareAndSet(false, true)) return
        val request = generation.incrementAndGet()
        state.value = state.value.copy(isLoading = true, failed = false)
        scope.launch {
            try {
                val isVi = isContextVi(appCtx)
                val city = resolveCity(appCtx, isVi)
                val result = fetchOpenMeteoForecast(city, isVi)
                finishRequest(request, city, result)
            } catch (_: Throwable) {
                finishRequest(request, null, null)
            }
        }
    }

    @Synchronized
    fun selectCity(context: Context, city: WeatherCityOption) {
        val appCtx = context.applicationContext
        val request = generation.incrementAndGet()
        saveCity(appCtx, city)
        lastSuccessMs = 0L
        val isVi = isContextVi(appCtx)
        state.value = defaultPlaceholder(isVi).copy(cityName = city.name, isLoading = true)
        isFetching.set(true)
        scope.launch {
            val result = runCatching { fetchOpenMeteoForecast(city, isVi) }.getOrNull()
            finishRequest(request, city, result)
        }
    }

    @Synchronized
    private fun finishRequest(request: Long, city: WeatherCityOption?, result: WeatherSnapshot?) {
        if (generation.get() != request) return
        if (result != null) {
            state.value = result
            lastSuccessMs = result.updatedAtMs
        } else {
            state.value = state.value.copy(isLoading = false, failed = true)
        }
        isFetching.set(false)
    }

    @Synchronized
    fun useAutomaticCity(context: Context) {
        val appCtx = context.applicationContext
        generation.incrementAndGet()
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        lastSuccessMs = 0L
        state.value = defaultPlaceholder(isContextVi(appCtx))
        isFetching.set(false)
        refresh(appCtx, true)
    }

    suspend fun searchCities(query: String, isZh: Boolean): List<WeatherCityOption> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        runCatching {
            val url = Uri.Builder()
                .scheme("https")
                .authority("geocoding-api.open-meteo.com")
                .appendEncodedPath("v1/search")
                .appendQueryParameter("name", trimmed)
                .appendQueryParameter("count", "8")
                .appendQueryParameter("language", if (OpalLocalePolicy.isVietnamese()) "vi" else "en")
                .appendQueryParameter("format", "json")
                .build()
                .toString()
            val body = httpGet(url) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return@runCatching emptyList()
            val list = ArrayList<WeatherCityOption>(results.length())
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val lat = obj.optDouble("latitude", Double.NaN)
                val lon = obj.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue
                val admin1 = obj.optString("admin1").trim()
                val country = obj.optString("country").trim()
                val admin = listOf(admin1, country).filter { it.isNotEmpty() }.distinct().joinToString(" · ")
                list.add(WeatherCityOption(name = name, admin = admin, latitude = lat, longitude = lon))
            }
            list
        }.getOrDefault(emptyList())
    }

    fun describeWeatherCode(code: Int, isZh: Boolean): String = if (OpalLocalePolicy.isVietnamese()) {
        when (code) {
            0 -> "Trời quang"
            1 -> "Ít mây"
            2 -> "Có mây"
            3 -> "Nhiều mây"
            45, 48 -> "Sương mù"
            51, 53, 55 -> "Mưa phùn"
            56, 57 -> "Mưa phùn lạnh"
            61 -> "Mưa nhỏ"
            63 -> "Mưa vừa"
            65 -> "Mưa to"
            66, 67 -> "Mưa băng"
            71 -> "Tuyết nhẹ"
            73 -> "Tuyết rơi"
            75, 77 -> "Tuyết dày"
            80, 81, 82 -> "Mưa rào"
            85, 86 -> "Mưa tuyết"
            95 -> "Dông"
            96, 99 -> "Dông kèm mưa đá"
            else -> "Có mây"
        }
    } else {
        when (code) {
            0 -> "Clear"
            1 -> "Mostly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61 -> "Light Rain"
            63 -> "Rain"
            65 -> "Heavy Rain"
            66, 67 -> "Freezing Rain"
            71 -> "Light Snow"
            73 -> "Snow"
            75, 77 -> "Heavy Snow"
            80, 81, 82 -> "Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Storm"
            else -> "Cloudy"
        }
    }

    private fun resolveCity(context: Context, isVi: Boolean): WeatherCityOption {
        loadSavedCity(context)?.let { return it }
        detectCityByIp()?.let { detected ->
            return detected
        }
        return if (isVi) {
            WeatherCityOption("Hà Nội", "Việt Nam", 21.0285, 105.8542)
        } else {
            WeatherCityOption("San Francisco", "California", 37.7749, -122.4194)
        }
    }

    private fun detectCityByIp(): WeatherCityOption? {
        runCatching {
            val primaryUrl = Uri.Builder()
                .scheme("https")
                .authority("ipwho.is")
                .path("/")
                .build()
                .toString()
            val body = httpGet(primaryUrl) ?: return@runCatching null
            val json = JSONObject(body)
            if (!json.optBoolean("success", true)) return@runCatching null
            val city = json.optString("city").trim()
            val lat = json.optDouble("latitude", Double.NaN)
            val lon = json.optDouble("longitude", Double.NaN)
            if (city.isNotEmpty() && !lat.isNaN() && !lon.isNaN()) {
                val region = json.optString("region").trim()
                val country = json.optString("country").trim()
                val admin = listOf(region, country).filter { it.isNotEmpty() }.distinct().joinToString(" · ")
                return WeatherCityOption(name = city, admin = admin, latitude = lat, longitude = lon)
            }
            null
        }.getOrNull()?.let { return it }

        return runCatching {
            val fallbackUrl = Uri.Builder()
                .scheme("https")
                .authority("get.geojs.io")
                .appendEncodedPath("v1/ip/geo.json")
                .build()
                .toString()
            val body = httpGet(fallbackUrl) ?: return@runCatching null
            val json = JSONObject(body)
            val city = json.optString("city").trim()
            val lat = json.optString("latitude").toDoubleOrNull() ?: Double.NaN
            val lon = json.optString("longitude").toDoubleOrNull() ?: Double.NaN
            if (city.isNotEmpty() && !lat.isNaN() && !lon.isNaN()) {
                val region = json.optString("region").trim()
                val country = json.optString("country").trim()
                val admin = listOf(region, country).filter { it.isNotEmpty() }.distinct().joinToString(" · ")
                WeatherCityOption(name = city, admin = admin, latitude = lat, longitude = lon)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun fetchOpenMeteoForecast(city: WeatherCityOption, isVi: Boolean): WeatherSnapshot? {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        val url = Uri.Builder()
            .scheme("https")
            .authority("api.open-meteo.com")
            .appendEncodedPath("v1/forecast")
            .appendQueryParameter("latitude", lat)
            .appendQueryParameter("longitude", lon)
            .appendQueryParameter("current", "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m")
            .appendQueryParameter("hourly", "temperature_2m,weather_code")
            .appendQueryParameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
            .appendQueryParameter("timezone", "auto")
            .appendQueryParameter("forecast_days", "5")
            .build()
            .toString()
        val body = httpGet(url) ?: return null
        val root = JSONObject(body)
        val current = root.optJSONObject("current") ?: return null

        val tempC = current.optDouble("temperature_2m", 22.0).roundToInt()
        val apparentC = current.optDouble("apparent_temperature", tempC.toDouble()).roundToInt()
        val humidity = current.optDouble("relative_humidity_2m", 55.0).roundToInt().coerceIn(0, 100)
        val windKmh = current.optDouble("wind_speed_10m", 8.0).roundToInt().coerceAtLeast(0)
        val weatherCode = current.optInt("weather_code", 1)
        val isDay = current.optInt("is_day", 1) == 1
        val currentIso = current.optString("time", "")

        val hourlyPoints = parseHourlyPoints(root.optJSONObject("hourly"), currentIso)
        val dailyPoints = parseDailyPoints(root.optJSONObject("daily"), isVi)
        val highC = dailyPoints.firstOrNull()?.maxC ?: (tempC + 3)
        val lowC = dailyPoints.firstOrNull()?.minC ?: (tempC - 4)

        return WeatherSnapshot(
            cityName = city.name,
            temperatureC = tempC,
            apparentTempC = apparentC,
            highC = highC,
            lowC = lowC,
            humidityPercent = humidity,
            windKmh = windKmh,
            weatherCode = weatherCode,
            isDay = isDay,
            hourly = hourlyPoints,
            daily = dailyPoints,
            isLoading = false,
            isPlaceholder = false,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    private fun parseHourlyPoints(hourlyObj: JSONObject?, currentIso: String): List<HourlyWeatherPoint> {
        if (hourlyObj == null) return emptyList()
        val times = hourlyObj.optJSONArray("time") ?: return emptyList()
        val temps = hourlyObj.optJSONArray("temperature_2m") ?: return emptyList()
        val codes = hourlyObj.optJSONArray("weather_code") ?: return emptyList()
        val count = minOf(times.length(), temps.length(), codes.length())
        if (count == 0) return emptyList()

        val currentHourPrefix = currentIso.take(13)
        var startIdx = 0
        if (currentHourPrefix.length == 13) {
            for (i in 0 until count) {
                val t = times.optString(i)
                if (t.take(13) > currentHourPrefix) {
                    startIdx = i
                    break
                }
            }
        }
        val out = ArrayList<HourlyWeatherPoint>(4)
        for (offset in 0 until 4) {
            val idx = startIdx + offset
            if (idx >= count) break
            val rawTime = times.optString(idx)
            val label = rawTime.substringAfter('T', rawTime).take(5)
            out.add(
                HourlyWeatherPoint(
                    hourLabel = label,
                    tempC = temps.optDouble(idx, 20.0).roundToInt(),
                    weatherCode = codes.optInt(idx, 1),
                ),
            )
        }
        return out
    }

    private fun parseDailyPoints(dailyObj: JSONObject?, isVi: Boolean): List<DailyWeatherPoint> {
        if (dailyObj == null) return emptyList()
        val times = dailyObj.optJSONArray("time") ?: return emptyList()
        val codes = dailyObj.optJSONArray("weather_code") ?: return emptyList()
        val maxs = dailyObj.optJSONArray("temperature_2m_max") ?: return emptyList()
        val mins = dailyObj.optJSONArray("temperature_2m_min") ?: return emptyList()
        val count = minOf(times.length(), codes.length(), maxs.length(), mins.length(), 4)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val out = ArrayList<DailyWeatherPoint>(count)
        for (i in 0 until count) {
            val dateStr = times.optString(i)
            val label = when (i) {
                0 -> if (isVi) "Hôm nay" else "Today"
                1 -> if (isVi) "Ngày mai" else "Tmrw"
                else -> formatWeekday(sdf, dateStr, isVi)
            }
            out.add(
                DailyWeatherPoint(
                    dayLabel = label,
                    weatherCode = codes.optInt(i, 1),
                    maxC = maxs.optDouble(i, 24.0).roundToInt(),
                    minC = mins.optDouble(i, 16.0).roundToInt(),
                ),
            )
        }
        return out
    }

    private fun formatWeekday(sdf: SimpleDateFormat, dateStr: String, isVi: Boolean): String {
        val date = runCatching { sdf.parse(dateStr) }.getOrNull() ?: return dateStr.takeLast(5)
        val cal = Calendar.getInstance().apply { time = date }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> if (isVi) "CN" else "Sun"
            Calendar.MONDAY -> if (isVi) "T2" else "Mon"
            Calendar.TUESDAY -> if (isVi) "T3" else "Tue"
            Calendar.WEDNESDAY -> if (isVi) "T4" else "Wed"
            Calendar.THURSDAY -> if (isVi) "T5" else "Thu"
            Calendar.FRIDAY -> if (isVi) "T6" else "Fri"
            Calendar.SATURDAY -> if (isVi) "T7" else "Sat"
            else -> dateStr.takeLast(5)
        }
    }

    private fun loadSavedCity(context: Context): WeatherCityOption? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_CITY_NAME, null)?.trim().orEmpty()
        if (name.isEmpty()) return null
        val latStr = prefs.getString(KEY_CITY_LAT, null) ?: return null
        val lonStr = prefs.getString(KEY_CITY_LON, null) ?: return null
        val lat = latStr.toDoubleOrNull() ?: return null
        val lon = lonStr.toDoubleOrNull() ?: return null
        val admin = prefs.getString(KEY_CITY_ADMIN, "").orEmpty()
        return WeatherCityOption(name = name, admin = admin, latitude = lat, longitude = lon)
    }

    private fun saveCity(context: Context, city: WeatherCityOption) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CITY_NAME, city.name)
            .putString(KEY_CITY_ADMIN, city.admin)
            .putString(KEY_CITY_LAT, city.latitude.toString())
            .putString(KEY_CITY_LON, city.longitude.toString())
            .apply()
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = HTTP_TIMEOUT_MS
                readTimeout = HTTP_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "OpalDesk/1.0")
            }
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun isContextVi(context: Context): Boolean =
        OpalLocalePolicy.isVietnamese(context)

    private fun isSystemVi(): Boolean =
        OpalLocalePolicy.isVietnamese()

    private fun defaultPlaceholder(isVi: Boolean): WeatherSnapshot = WeatherSnapshot(
        cityName = if (isVi) "Hà Nội" else "San Francisco",
        temperatureC = 22,
        apparentTempC = 21,
        highC = 25,
        lowC = 17,
        humidityPercent = 58,
        windKmh = 12,
        weatherCode = 1,
        isDay = true,
        hourly = listOf(
            HourlyWeatherPoint("14:00", 23, 1),
            HourlyWeatherPoint("15:00", 24, 2),
            HourlyWeatherPoint("16:00", 23, 2),
            HourlyWeatherPoint("17:00", 21, 1),
        ),
        daily = listOf(
            DailyWeatherPoint(if (isVi) "Hôm nay" else "Today", 1, 25, 17),
            DailyWeatherPoint(if (isVi) "Ngày mai" else "Tmrw", 2, 24, 16),
            DailyWeatherPoint(if (isVi) "Ngày kia" else "Day 3", 61, 21, 15),
            DailyWeatherPoint(if (isVi) "Ngày 4" else "Day 4", 0, 26, 17),
        ),
        isLoading = false,
        isPlaceholder = true,
    )
}
