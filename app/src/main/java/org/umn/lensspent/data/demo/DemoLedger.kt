package org.umn.lensspent.data.demo

import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import org.umn.lensspent.data.model.CaptureSource
import org.umn.lensspent.data.model.CaptureStatus
import org.umn.lensspent.data.repository.TransactionRepository

/**
 * One sample expense.
 *
 * The category is a name, not an id: Room assigns ids at insert time, so a hardcoded `categoryId = 2`
 * would break the moment the seeding order changed. The seeder looks the name up against the taxonomy
 * actually on the device.
 *
 * [daysAgo] counts back from today, so the demo always covers the last four weeks no matter when the
 * app is installed.
 */
data class DemoExpense(
    val merchant: String,
    val amountRupiah: Long,
    val categoryName: String,
    val daysAgo: Int,
    val note: String? = null,
    /**
     * Whether this row was "scanned" rather than typed.
     *
     * The seeder writes a real capture row for these and links the transaction to it, so the detail
     * screen's "From a receipt photo" is backed by something in the database instead of by a flag on
     * the demo data. It also means the seeded ledger exercises both paths the app actually has.
     */
    val fromReceipt: Boolean = false,
    /**
     * A day in the past counted from the first of the current month, when the row is older than
     * [daysAgo] can conveniently express.
     *
     * The two-week ledger below exists to give the dashboard and the Daily/Weekly tabs something
     * believable. The half-year tab needs a different thing: whole months, across a whole year, or it
     * graphs three bars against twelve and cannot be judged. This offset counts months back from the
     * current one, so the history stays anchored to today whenever the app is installed.
     */
    val monthsAgo: Int? = null,
    /** Which day of that month, used with [monthsAgo]. */
    val dayOfMonth: Int = 12
)

/**
 * The ledger a fresh install starts with in the demo build.
 *
 * It is deliberately not a set of ten identical rows: it covers all nine categories, amounts from a
 * Rp 25.000 warteg lunch to a Rp 449.000 jacket, two purchases on the same day so the Daily tab has more
 * than one bar, and a four-week spread so Weekly and Yearly are not empty. Several rows carry a note and
 * the rest do not, because a detail screen that only ever renders a note is a detail screen that has
 * never been checked with the field missing.
 *
 * The merchants are real places on the Gading Serpong campus strip so the numbers look like a student's
 * spending rather than like placeholder text.
 */
val DemoLedger: List<DemoExpense> = listOf(
    DemoExpense("Kopi Kenangan Gading Serpong", 28_000, "Dining", 0, "Iced coffee before class"),
    DemoExpense("Indomaret Kelapa Dua", 87_500, "Groceries", 0, "Weekly snacks and water", fromReceipt = true),
    DemoExpense("Gojek to Campus", 32_000, "Transport", 1),
    DemoExpense("Uniqlo Summarecon Mall", 449_000, "Shopping", 2, "Jacket, end-of-season sale", fromReceipt = true),
    DemoExpense("Token Listrik PLN", 200_000, "Bills", 3, "Kos meter top-up"),
    DemoExpense("Apotek K-24", 65_500, "Health", 4, fromReceipt = true),
    DemoExpense("Bioskop XXI CGV", 75_000, "Entertainment", 5, "Two tickets, student price"),
    DemoExpense("Buku Algoritma & Struktur Data", 189_000, "Education", 7),
    DemoExpense("GrabFood Nasi Padang", 54_000, "Dining", 8),
    DemoExpense("Warteg Bahari", 25_000, "Dining", 9, "Lunch with the group"),
    DemoExpense("Alfamart Serpong", 43_200, "Groceries", 11, fromReceipt = true),
    DemoExpense("Pulsa Telkomsel 50GB", 150_000, "Bills", 13),
    DemoExpense("Steam - co-op game", 129_000, "Entertainment", 15),
    DemoExpense("Indomaret", 35_000, "Groceries", 18),
    DemoExpense("Klinik Gigi Serpong", 350_000, "Health", 21, "Scaling, annual visit"),
    DemoExpense("Shopee - USB-C cable", 89_000, "Shopping", 24),
    DemoExpense("Pertamina Pertalite", 100_000, "Transport", 26, fromReceipt = true),
    DemoExpense("Laundry Kiloan", 30_000, "Other", 28)
)

/**
 * A year of monthly totals, so the half-year tab has a shape to show.
 *
 * The ledger above is a realistic two weeks; this is the same student's year, rounded to a handful of
 * rows per month rather than the hundreds a real year would hold. Amounts are chosen so the halves
 * differ from each other - a term-start month costs more than a quiet one - because a demo where every
 * bar is the same height proves nothing about the chart.
 *
 * Every month has at least two rows, so no half shows an empty bar.
 */
val DemoHistory: List<DemoExpense> = buildList {
    // monthsAgo 0 is the current month; 11 is eleven months back, which is the earliest month the chart can show.
    val plan = listOf(
        // (monthsAgo, [(merchant, amount, category, day)])
        Triple(0, listOf(
            Triple("Indomaret Kelapa Dua", 87_500L, "Groceries"),
            Triple("Kopi Kenangan", 28_000L, "Dining")
        ), 3),
        Triple(1, listOf(
            Triple("Buku Referensi Kuliah", 245_000L, "Education"),
            Triple("Warteg Bahari", 26_000L, "Dining"),
            Triple("Gojek to Campus", 31_000L, "Transport")
        ), 8),
        Triple(2, listOf(
            Triple("Uniqlo", 389_000L, "Shopping"),
            Triple("Apotek K-24", 72_000L, "Health")
        ), 14),
        Triple(3, listOf(
            Triple("Token Listrik PLN", 200_000L, "Bills"),
            Triple("GrabFood", 61_000L, "Dining")
        ), 5),
        Triple(4, listOf(
            Triple("Klinik Gigi", 350_000L, "Health"),
            Triple("Laundry Kiloan", 30_000L, "Other")
        ), 19),
        Triple(5, listOf(
            Triple("Bioskop XXI", 75_000L, "Entertainment"),
            Triple("Alfamart", 43_200L, "Groceries")
        ), 11),
        Triple(6, listOf(
            Triple("Steam - game sale", 129_000L, "Entertainment"),
            Triple("Pertamina Pertalite", 100_000L, "Transport")
        ), 22),
        Triple(7, listOf(
            Triple("Shopee - dorm supplies", 189_000L, "Shopping"),
            Triple("Warteg Bahari", 24_000L, "Dining"),
            Triple("Pulsa Telkomsel", 150_000L, "Bills")
        ), 9),
        Triple(8, listOf(
            Triple("Indomaret", 52_000L, "Groceries"),
            Triple("Gojek to Campus", 28_000L, "Transport")
        ), 16),
        Triple(9, listOf(
            Triple("Buku Algoritma", 189_000L, "Education"),
            Triple("Kopi Kenangan", 32_000L, "Dining")
        ), 7),
        Triple(10, listOf(
            Triple("Uniqlo", 449_000L, "Shopping"),
            Triple("Apotek K-24", 65_500L, "Health")
        ), 21),
        Triple(11, listOf(
            Triple("Token Listrik PLN", 210_000L, "Bills"),
            Triple("GrabFood", 58_000L, "Dining")
        ), 13)
    )

    plan.forEach { (monthsAgo, rows, day) ->
        rows.forEachIndexed { index, (merchant, amount, category) ->
            add(
                DemoExpense(
                    merchant = merchant,
                    amountRupiah = amount,
                    categoryName = category,
                    daysAgo = 0,
                    monthsAgo = monthsAgo,
                    dayOfMonth = day + index * 3
                )
            )
        }
    }
}

/**
 * Writes [DemoLedger] into the ledger, once, and only into an empty one.
 *
 * Returns whether anything was written, which is what makes the call idempotent from the application's
 * point of view: a second launch finds a non-empty ledger and does nothing. It never merges demo rows
 * into a ledger the user has already started, because there is no way to tell which of those rows are
 * theirs afterwards.
 *
 * Times of day advance through the working day rather than all landing at 00:00, so the "most recent
 * first" ordering inside a single day is stable instead of being decided by insert order.
 */
class DemoLedgerSeeder(
    private val repository: TransactionRepository,
    private val clock: Clock = Clock.systemDefaultZone()
) {

    suspend fun seedIfEmpty(): Boolean {
        if (repository.observeTransactions(1).first().isNotEmpty()) return false

        val categoryIdsByName = repository.observeCategories().first().associate { it.name to it.id }
        val today = LocalDate.now(clock)

        // The recent ledger and the year-long history are one seeding pass: a ledger with only the two
        // weeks would leave the half-year tab as empty bars, which is exactly what the chart cannot
        // demonstrate.
        (DemoLedger + DemoHistory).forEachIndexed { index, entry ->
            // A taxonomy the app failed to seed is not a reason to half-write the demo ledger: the
            // category is a foreign key, so an unresolved name would throw on the first insert.
            val categoryId = categoryIdsByName[entry.categoryName] ?: return@forEachIndexed

            // Seeded rows sit on fixed midday-ish slots. Two of them are dated today, so their times
            // start at 00:30 and step backwards through the small hours: anything the user adds during
            // the day is later than them and therefore sits above them in the list. A seeded row with
            // an evening time would outrank a real afternoon entry, which reads as the app having lost
            // it.
            val seededTime = if (entry.monthsAgo == null && entry.daysAgo == 0) {
                LocalTime.of(0, 30).plusMinutes((index % 4) * 90L)
            } else {
                LocalTime.of(9 + (index * 3) % 11, 30)
            }

            // History rows land on their own day of a month counted back from this one; the day is
            // clamped so a 31st in a 30-day month does not throw.
            val date = if (entry.monthsAgo != null) {
                val month = today.withDayOfMonth(1).minusMonths(entry.monthsAgo.toLong())
                month.withDayOfMonth(entry.dayOfMonth.coerceAtMost(month.lengthOfMonth()))
            } else {
                today.minusDays(entry.daysAgo.toLong())
            }

            val occurredAt = date
                .atTime(seededTime)
                .atZone(clock.zone)
                .toInstant()
                .toEpochMilli()

            // A real capture row for the scanned ones, marked confirmed, so the link the detail screen
            // reads ("From a receipt photo") points at a row that exists rather than at a made-up id.
            val captureId = if (entry.fromReceipt) {
                repository.recordCapture(
                    sourceUri = "content://org.umn.lensspent.demo/receipt-${index + 1}.jpg",
                    source = CaptureSource.PICKER,
                    capturedAt = occurredAt
                ).also { id -> repository.updateCaptureStatus(id, CaptureStatus.CONFIRMED) }
            } else {
                null
            }

            repository.addTransaction(
                merchant = entry.merchant,
                amount = entry.amountRupiah,
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = entry.note,
                captureId = captureId
            )
        }
        return true
    }
}
