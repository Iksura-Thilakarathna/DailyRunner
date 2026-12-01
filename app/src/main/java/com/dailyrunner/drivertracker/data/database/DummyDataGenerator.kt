package com.dailyrunner.drivertracker.data.database

import com.dailyrunner.drivertracker.data.model.DailyTrip
import com.dailyrunner.drivertracker.data.model.WeeklyCheque
import com.dailyrunner.drivertracker.util.PayPeriodUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.round

data class DummyDataBundle(
    val trips: List<DailyTrip>,
    val cheques: List<WeeklyCheque>
)

object DummyDataGenerator {

    private data class RouteTemplate(
        val distanceKm: Double,
        val destinations: String,
        val notes: String? = null
    )

    private val routeTemplates = listOf(
        RouteTemplate(74.0, "Warehouse -> Peliyagoda -> Colombo Fort", "Morning retail dispatch"),
        RouteTemplate(92.0, "Colombo Fort -> Galle Road -> Dehiwala", null),
        RouteTemplate(116.0, "Warehouse -> Kandy Road -> Kadawatha", "Heavy traffic near Kiribathgoda"),
        RouteTemplate(68.0, "Port -> Peliyagoda -> Warehouse", "Priority container pickup"),
        RouteTemplate(105.0, "Airport -> Ja-Ela -> Peliyagoda", "Fuel top-up Rs. 5,000"),
        RouteTemplate(84.0, "Warehouse -> Colombo Fort -> Port", null),
        RouteTemplate(98.0, "Colombo Fort -> Galle Road -> Moratuwa", "Afternoon multi-stop run"),
        RouteTemplate(62.0, "Peliyagoda -> Kandy Road -> Warehouse", null),
        RouteTemplate(112.0, "Port -> Colombo Fort -> Airport", "Express cargo transfer"),
        RouteTemplate(79.0, "Warehouse -> Galle Road -> Colombo Fort", null)
    )

    fun generateSampleData(ratePerKm: Double): DummyDataBundle {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val currentPeriod = PayPeriodUtils.getPayPeriodForDate(today)

        // Start 3 full Fri-Thu pay cycles before the current cycle so all tabs have rich history
        val startDate = currentPeriod.startDate.minusWeeks(3)
        val trips = mutableListOf<DailyTrip>()
        val payPeriodIds = linkedMapOf<String, Pair<LocalDate, LocalDate>>()

        var currentOdometer = 48120.0
        var templateIndex = 0
        var cursor = startDate

        while (!cursor.isAfter(yesterday)) {
            val isoDate = cursor.format(PayPeriodUtils.ISO_FORMATTER)
            val period = PayPeriodUtils.getPayPeriodForDate(cursor)
            payPeriodIds.putIfAbsent(period.weekId, period.startDate to period.endDate)

            // Mark Sundays as Off Days (except yesterday so Today always has a previous End KM prefill)
            val isOffDay = cursor.dayOfWeek == DayOfWeek.SUNDAY && cursor != yesterday
            val dayTimestamp = cursor.atTime(18, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            if (isOffDay) {
                trips.add(
                    DailyTrip(
                        id = "sample_$isoDate",
                        date = isoDate,
                        startKm = 0.0,
                        endKm = 0.0,
                        totalKm = 0.0,
                        ratePerKm = ratePerKm,
                        totalEarnings = 0.0,
                        destinations = "No Work Day",
                        notes = "Sunday rest & routine vehicle check",
                        isNoWork = true,
                        createdAt = dayTimestamp,
                        updatedAt = dayTimestamp
                    )
                )
            } else {
                val template = routeTemplates[templateIndex % routeTemplates.size]
                templateIndex++
                val startKm = currentOdometer
                val endKm = round(startKm + template.distanceKm)
                val totalKm = template.distanceKm
                currentOdometer = endKm

                trips.add(
                    DailyTrip(
                        id = "sample_$isoDate",
                        date = isoDate,
                        startKm = startKm,
                        endKm = endKm,
                        totalKm = totalKm,
                        ratePerKm = ratePerKm,
                        totalEarnings = totalKm * ratePerKm,
                        destinations = template.destinations,
                        notes = template.notes,
                        isNoWork = false,
                        createdAt = dayTimestamp,
                        updatedAt = dayTimestamp
                    )
                )
            }

            cursor = cursor.plusDays(1)
        }

        // Mark older completed weeks (2+ cycles ago) as PAID; keep last completed week & current week UNPAID
        val cheques = payPeriodIds.map { (weekId, range) ->
            val (weekStart, weekEnd) = range
            val isOlderCompletedWeek = weekEnd.isBefore(currentPeriod.startDate.minusDays(7))
            val paidAt = if (isOlderCompletedWeek) {
                weekEnd.plusDays(1)
                    .atTime(11, 0)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            } else {
                null
            }
            WeeklyCheque(
                weekId = weekId,
                startDate = weekStart.format(PayPeriodUtils.ISO_FORMATTER),
                endDate = weekEnd.format(PayPeriodUtils.ISO_FORMATTER),
                isPaid = isOlderCompletedWeek,
                paidAt = paidAt
            )
        }

        return DummyDataBundle(trips = trips, cheques = cheques)
    }
}
