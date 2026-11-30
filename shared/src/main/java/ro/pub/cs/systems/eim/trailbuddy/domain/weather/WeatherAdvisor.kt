package ro.pub.cs.systems.eim.trailbuddy.domain.weather

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class AdviceLevel { OK, INFO, WARNING, DANGER }

data class WeatherAdvice(val level: AdviceLevel, val message: String)

data class HourlyForecast(
    val epochSeconds: Long,
    val temperatureC: Double?,
    val precipitationProbability: Int?,
    val weatherCode: Int?,
    val windKmh: Double?,
)

data class WeatherSnapshot(
    val nowEpochSeconds: Long,
    val temperatureC: Double,
    val apparentTemperatureC: Double?,
    val windKmh: Double?,
    val gustsKmh: Double?,
    val weatherCode: Int,
    val hourly: List<HourlyForecast>,
    val sunriseEpochSeconds: Long?,
    val sunsetEpochSeconds: Long?,
    val utcOffsetSeconds: Int,
)

class WeatherAdvisor(private val lookaheadHours: Int = 6) {
    fun assess(snapshot: WeatherSnapshot, plannedDurationMinutes: Int): List<WeatherAdvice> {
        val advice = mutableListOf<WeatherAdvice>()
        val horizon = snapshot.nowEpochSeconds + lookaheadHours * 3600L
        val next = snapshot.hourly.filter { it.epochSeconds in snapshot.nowEpochSeconds..horizon }

        val storm = next.firstOrNull { WmoCode.isThunderstorm(it.weatherCode) }
        if (WmoCode.isThunderstorm(snapshot.weatherCode)) {
            advice += WeatherAdvice(AdviceLevel.DANGER, "Furtuna acum in zona. Evita crestele si zonele expuse.")
        } else if (storm != null) {
            advice += WeatherAdvice(
                AdviceLevel.DANGER,
                "Furtuna prognozata in jur de ${formatTime(storm.epochSeconds, snapshot.utcOffsetSeconds)}.",
            )
        }

        val gust = snapshot.gustsKmh ?: snapshot.windKmh
        val maxWind = (listOfNotNull(gust) + next.mapNotNull { it.windKmh }).maxOrNull()
        if (maxWind != null) {
            if (maxWind >= 70) {
                advice += WeatherAdvice(AdviceLevel.DANGER, "Vant foarte puternic (pana la ${maxWind.roundToInt()} km/h).")
            } else if (maxWind >= 45) {
                advice += WeatherAdvice(AdviceLevel.WARNING, "Vant puternic (pana la ${maxWind.roundToInt()} km/h) pe creste.")
            }
        }

        val rainy = next.maxByOrNull { it.precipitationProbability ?: 0 }
        val rainProbability = rainy?.precipitationProbability ?: 0
        if (rainProbability >= 70) {
            advice += WeatherAdvice(
                AdviceLevel.WARNING,
                "Precipitatii probabile ($rainProbability%) in jur de ${formatTime(rainy!!.epochSeconds, snapshot.utcOffsetSeconds)}.",
            )
        } else if (rainProbability >= 40) {
            advice += WeatherAdvice(AdviceLevel.INFO, "Posibile precipitatii ($rainProbability%). Ia o geaca de ploaie.")
        }

        if (WmoCode.isSnow(snapshot.weatherCode) || next.any { WmoCode.isSnow(it.weatherCode) }) {
            advice += WeatherAdvice(AdviceLevel.WARNING, "Ninsoare in zona. Verifica echipamentul de iarna.")
        }

        val feelsLike = snapshot.apparentTemperatureC ?: snapshot.temperatureC
        when {
            feelsLike <= -10 -> advice += WeatherAdvice(AdviceLevel.DANGER, "Frig extrem (se simte ca ${feelsLike.roundToInt()}°C).")
            feelsLike <= 0 -> advice += WeatherAdvice(AdviceLevel.WARNING, "Temperatura resimtita sub 0°C (${feelsLike.roundToInt()}°C).")
            snapshot.temperatureC >= 32 -> advice += WeatherAdvice(AdviceLevel.WARNING, "Canicula (${snapshot.temperatureC.roundToInt()}°C). Ia apa suficienta.")
        }

        advice += daylightAdvice(snapshot, plannedDurationMinutes)

        if (advice.none { it.level >= AdviceLevel.WARNING }) {
            advice += WeatherAdvice(AdviceLevel.OK, "Conditii bune pentru drumetie.")
        }
        return advice.sortedByDescending { it.level }
    }

    private fun daylightAdvice(snapshot: WeatherSnapshot, plannedDurationMinutes: Int): List<WeatherAdvice> {
        val sunset = snapshot.sunsetEpochSeconds ?: return emptyList()
        val sunrise = snapshot.sunriseEpochSeconds
        val now = snapshot.nowEpochSeconds
        if (now >= sunset || (sunrise != null && now < sunrise)) {
            return listOf(WeatherAdvice(AdviceLevel.WARNING, "Este intuneric. Ia frontala si anunta pe cineva traseul."))
        }
        val minutesOfLight = ((sunset - now) / 60).toInt()
        val sunsetText = formatTime(sunset, snapshot.utcOffsetSeconds)
        return if (minutesOfLight < plannedDurationMinutes) {
            listOf(
                WeatherAdvice(
                    AdviceLevel.WARNING,
                    "Apusul e la $sunsetText: mai ai ${formatMinutes(minutesOfLight)} de lumina, mai putin decat traseul planificat.",
                ),
            )
        } else {
            listOf(WeatherAdvice(AdviceLevel.INFO, "Apusul e la $sunsetText (${formatMinutes(minutesOfLight)} de lumina)."))
        }
    }

    companion object {
        private val HOUR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun formatTime(epochSeconds: Long, utcOffsetSeconds: Int): String =
            Instant.ofEpochSecond(epochSeconds).atOffset(ZoneOffset.ofTotalSeconds(utcOffsetSeconds)).format(HOUR_FORMAT)

        fun formatMinutes(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h == 0 -> "$m min"
                m == 0 -> "$h h"
                else -> "$h h $m min"
            }
        }

        fun overallLevel(advice: List<WeatherAdvice>): AdviceLevel =
            advice.map { it.level }.filter { it >= AdviceLevel.WARNING }.maxOrNull() ?: AdviceLevel.OK
    }
}

object WmoCode {
    fun describe(code: Int?): String = when (code) {
        0 -> "Senin"
        1 -> "Predominant senin"
        2 -> "Partial noros"
        3 -> "Innorat"
        45, 48 -> "Ceata"
        51, 53, 55 -> "Burnita"
        56, 57 -> "Burnita inghetata"
        61, 63, 65 -> "Ploaie"
        66, 67 -> "Ploaie inghetata"
        71, 73, 75 -> "Ninsoare"
        77 -> "Graunte de zapada"
        80, 81, 82 -> "Averse de ploaie"
        85, 86 -> "Averse de ninsoare"
        95 -> "Furtuna"
        96, 99 -> "Furtuna cu grindina"
        else -> "Necunoscut"
    }

    fun emoji(code: Int?, isDay: Boolean = true): String = when (code) {
        0, 1 -> if (isDay) "☀️" else "🌙"
        2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"
        in 71..77, 85, 86 -> "🌨️"
        in 95..99 -> "⛈️"
        else -> "🌡️"
    }

    fun isThunderstorm(code: Int?): Boolean = code != null && code in 95..99
    fun isSnow(code: Int?): Boolean = code != null && (code in 71..77 || code == 85 || code == 86)
}
