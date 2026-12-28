package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class HourlyForecast(
    val hourLabel: String,
    val tempC: Int,
    val precipProb: Int,
    val weatherCode: Int
)

data class DailyForecast(
    val dayLabel: String,
    val maxC: Int,
    val minC: Int,
    val precipProb: Int,
    val weatherCode: Int
)

data class WeatherSnapshot(
    val tempC: Int,
    val feelsLikeC: Int,
    val humidityPct: Int,
    val windKmh: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val conditionText: String,
    val alertBanner: String?,
    val updatedAtLabel: String,
    val sourceName: String = "Open-Meteo",
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>
)

class WeatherRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(city: CityConfig): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.lat}&longitude=${city.lng}" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=America%2FArgentina%2FCordoba&forecast_days=7"

            val request = Request.Builder().url(url).get().build()
            val body = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Open-Meteo respondió HTTP ${response.code}")
                    )
                }
                response.body?.string()
                    ?: return@withContext Result.failure(IllegalStateException("Respuesta meteorológica vacía"))
            }

            val root = JSONObject(body)
            val current = root.getJSONObject("current")
            val tempC = current.optDouble("temperature_2m", 0.0).toInt()
            val feelsLike = current.optDouble("apparent_temperature", tempC.toDouble()).toInt()
            val humidity = current.optInt("relative_humidity_2m", 0)
            val wind = current.optDouble("wind_speed_10m", 0.0).toInt()
            val precip = current.optDouble("precipitation", 0.0)
            val code = current.optInt("weather_code", 0)

            val hourlyObj = root.getJSONObject("hourly")
            val hTimes = hourlyObj.getJSONArray("time")
            val hTemps = hourlyObj.getJSONArray("temperature_2m")
            val hPrecip = hourlyObj.getJSONArray("precipitation_probability")
            val hCodes = hourlyObj.getJSONArray("weather_code")
            val nowHourPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
            var startIdx = 0
            for (i in 0 until hTimes.length()) {
                if (hTimes.getString(i).startsWith(nowHourPrefix)) {
                    startIdx = i
                    break
                }
            }
            val hourlyList = mutableListOf<HourlyForecast>()
            for (i in startIdx until minOf(startIdx + 12, hTimes.length())) {
                val rawTime = hTimes.getString(i)
                val hh = rawTime.substringAfter("T", "00:00").take(5)
                hourlyList.add(
                    HourlyForecast(
                        hourLabel = hh,
                        tempC = hTemps.optDouble(i, 0.0).toInt(),
                        precipProb = hPrecip.optInt(i, 0),
                        weatherCode = hCodes.optInt(i, 0)
                    )
                )
            }

            val dailyObj = root.getJSONObject("daily")
            val dDates = dailyObj.getJSONArray("time")
            val dCodes = dailyObj.getJSONArray("weather_code")
            val dMax = dailyObj.getJSONArray("temperature_2m_max")
            val dMin = dailyObj.getJSONArray("temperature_2m_min")
            val dPrecip = dailyObj.getJSONArray("precipitation_probability_max")
            val parseDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dayFmt = SimpleDateFormat("EEE d", Locale("es", "AR"))
            val dailyList = mutableListOf<DailyForecast>()
            for (i in 0 until minOf(7, dDates.length())) {
                val label = when (i) {
                    0 -> "Hoy"
                    1 -> "Mañana"
                    else -> {
                        val parsed = runCatching { parseDate.parse(dDates.getString(i)) }.getOrNull()
                        if (parsed != null) dayFmt.format(parsed).replaceFirstChar { it.uppercase() } else dDates.getString(i)
                    }
                }
                dailyList.add(
                    DailyForecast(
                        dayLabel = label,
                        maxC = dMax.optDouble(i, 0.0).toInt(),
                        minC = dMin.optDouble(i, 0.0).toInt(),
                        precipProb = dPrecip.optInt(i, 0),
                        weatherCode = dCodes.optInt(i, 0)
                    )
                )
            }

            val alertBanner = when {
                code in listOf(96, 99) -> "Posible tormenta severa con granizo. Verificá alertas oficiales del SMN."
                code == 95 -> "Tormenta eléctrica detectada en la zona. Extremá precauciones."
                wind >= 50 -> "Vientos fuertes ($wind km/h). Asegurá objetos en balcones y patios."
                code in listOf(65, 82) || precip >= 10.0 -> "Lluvias intensas registradas. Posibles calles anegadas."
                else -> null
            }

            val updatedLabel = SimpleDateFormat("HH:mm", Locale("es", "AR")).format(Date())
            Result.success(
                WeatherSnapshot(
                    tempC = tempC,
                    feelsLikeC = feelsLike,
                    humidityPct = humidity,
                    windKmh = wind,
                    precipitationMm = precip,
                    weatherCode = code,
                    conditionText = wmoToSpanish(code),
                    alertBanner = alertBanner,
                    updatedAtLabel = updatedLabel,
                    hourly = hourlyList,
                    daily = dailyList
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun wmoToSpanish(code: Int): String = when (code) {
            0 -> "Despejado"
            1 -> "Mayormente despejado"
            2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla o neblina"
            51, 53, 55 -> "Llovizna"
            56, 57 -> "Llovizna helada"
            61 -> "Lluvia leve"
            63 -> "Lluvia moderada"
            65 -> "Lluvia fuerte"
            66, 67 -> "Lluvia helada"
            71, 73, 75 -> "Nieve"
            80, 81 -> "Chaparrones"
            82 -> "Chaparrones fuertes"
            95 -> "Tormenta eléctrica"
            96, 99 -> "Tormenta con granizo"
            else -> "Condición variable"
        }
    }
}
