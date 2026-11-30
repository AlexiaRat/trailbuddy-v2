package ro.pub.cs.systems.eim.trailbuddy.data.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ro.pub.cs.systems.eim.trailbuddy.data.settings.SettingsRepository
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.HourlyForecast
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WeatherSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

data class WeatherReport(
    val snapshot: WeatherSnapshot,
    val isDay: Boolean,
    val elevation: Double?,
    val todayMinC: Double?,
    val todayMaxC: Double?,
    val fetchedAt: Long,

    val fromCache: Boolean,
)

class WeatherRepository(
    private val api: OpenMeteoApi,
    private val settings: SettingsRepository,
    private val json: Json,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun forecast(latitude: Double, longitude: Double): WeatherReport = withContext(Dispatchers.IO) {
        try {
            val response = api.forecast(latitude, longitude)
            val now = clock()
            settings.saveWeather(json.encodeToString(ForecastResponse.serializer(), response), now)
            response.toReport(now, fromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = settings.cachedWeather() ?: throw e
            val response = json.decodeFromString(ForecastResponse.serializer(), cached.json)
            response.toReport(cached.fetchedAt, fromCache = true)
        }
    }

    private fun ForecastResponse.toReport(fetchedAt: Long, fromCache: Boolean): WeatherReport {
        val offset = ZoneOffset.ofTotalSeconds(utcOffsetSeconds)
        fun epoch(localIso: String): Long? = runCatching { LocalDateTime.parse(localIso).toEpochSecond(offset) }.getOrNull()

        val hours = hourly?.let { h ->
            h.time.indices.mapNotNull { i ->
                val t = epoch(h.time[i]) ?: return@mapNotNull null
                HourlyForecast(
                    epochSeconds = t,
                    temperatureC = h.temperature.getOrNull(i),
                    precipitationProbability = h.precipitationProbability.getOrNull(i),
                    weatherCode = h.weatherCode.getOrNull(i),
                    windKmh = h.windSpeed.getOrNull(i),
                )
            }
        }.orEmpty()

        val nowSeconds = clock() / 1000
        val today = LocalDateTime.ofEpochSecond(nowSeconds, 0, offset).toLocalDate()
        val dayIndex = daily?.time?.indexOfFirst { runCatching { LocalDate.parse(it) == today }.getOrDefault(false) }
            ?.takeIf { it >= 0 } ?: 0

        val c = current
        val snapshot = WeatherSnapshot(
            nowEpochSeconds = nowSeconds,
            temperatureC = c?.temperature ?: hours.firstOrNull()?.temperatureC ?: 0.0,
            apparentTemperatureC = c?.apparentTemperature,
            windKmh = c?.windSpeed,
            gustsKmh = c?.windGusts,
            weatherCode = c?.weatherCode ?: hours.firstOrNull()?.weatherCode ?: 0,
            hourly = hours,
            sunriseEpochSeconds = daily?.sunrise?.getOrNull(dayIndex)?.let(::epoch),
            sunsetEpochSeconds = daily?.sunset?.getOrNull(dayIndex)?.let(::epoch),
            utcOffsetSeconds = utcOffsetSeconds,
        )
        return WeatherReport(
            snapshot = snapshot,
            isDay = (c?.isDay ?: 1) == 1,
            elevation = elevation,
            todayMinC = daily?.temperatureMin?.getOrNull(dayIndex),
            todayMaxC = daily?.temperatureMax?.getOrNull(dayIndex),
            fetchedAt = fetchedAt,
            fromCache = fromCache,
        )
    }
}
