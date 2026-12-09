package org.umn.lensspent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.umn.lensspent.data.extraction.CaptureExtractor
import org.umn.lensspent.data.extraction.ExtractionStep
import org.umn.lensspent.data.model.Capture
import org.umn.lensspent.data.model.CaptureSource
import org.umn.lensspent.data.model.CaptureStatus
import org.umn.lensspent.data.model.Category
import org.umn.lensspent.data.model.ExpenseDraft
import org.umn.lensspent.data.model.MerchantCorrection
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.data.repository.TransactionRepository
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * The duplicate warning and the remember-correction write, driven through the real ViewModel.
 *
 * The repository is a hand-written double rather than Room: what is being pinned is the *order* of
 * decisions - look up, warn, then write only when answered - and a database would only make the
 * fixture slower without making the assertion stronger.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseReviewDuplicateTest {

    private val dispatcher = StandardTestDispatcher()
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val today = LocalDate.of(2026, 12, 9)
    private val clock: Clock = Clock.fixed(
        today.atTime(12, 0).atZone(zone).toInstant(),
        zone
    )

    private val food = Category(id = 7L, name = "Food", iconKey = "dining", colorHex = "#FF7043")

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a duplicate is warned about and nothing is written until the user answers`() = runTest(dispatcher) {
        val repository = RecordingRepository(
            existing = Transaction(
                id = 42L,
                merchant = "Alfamart",
                amount = 43_200L,
                category = food,
                occurredAt = today.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
            )
        )
        val viewModel = viewModel(repository)
        viewModel.start(captureId = 1L)
        advanceUntilIdle()

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.value as ExpenseReviewUiState.Editing
        assertEquals(42L, state.duplicate?.id)
        assertEquals("Alfamart", state.duplicate?.merchant)
        // The whole point: a warning is not a write.
        assertEquals(0, repository.writes.size)
    }

    @Test
    fun `save anyway writes exactly once`() = runTest(dispatcher) {
        val repository = RecordingRepository(existing = existingDuplicate())
        val viewModel = viewModel(repository)
        viewModel.start(1L)
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()

        viewModel.saveAnyway()
        advanceUntilIdle()

        assertEquals(1, repository.writes.size)
        // The write carries the draft as it stands - the OCR merchant here, since nothing was edited.
        assertEquals("Alfamrt Serpong", repository.writes.single().merchant)
    }

    @Test
    fun `cancelling the warning returns to the draft with its edits intact`() = runTest(dispatcher) {
        val repository = RecordingRepository(existing = existingDuplicate())
        val viewModel = viewModel(repository)
        viewModel.start(1L)
        advanceUntilIdle()
        viewModel.onMerchantChange("Alfamart Serpong")
        viewModel.onAmountChange("43200")
        viewModel.save()
        advanceUntilIdle()

        viewModel.dismissDuplicate()
        advanceUntilIdle()

        val state = viewModel.uiState.value as ExpenseReviewUiState.Editing
        assertEquals(null, state.duplicate)
        // Draft preservation: the edited merchant is still there, not reset to the OCR reading.
        assertEquals("Alfamart Serpong", state.merchant)
        assertEquals(0, repository.writes.size)
    }

    /** Opting in is meaningless unless the write happens; a discarded draft must remember nothing. */
    @Test
    fun `a remembered correction is only written once the expense saves`() = runTest(dispatcher) {
        val repository = RecordingRepository(existing = null)
        val viewModel = viewModel(repository)
        viewModel.start(1L)
        advanceUntilIdle()
        viewModel.onMerchantChange("Alfamart Serpong")
        viewModel.onAmountChange("43200")
        viewModel.onRememberCorrectionChange(true)
        advanceUntilIdle()

        // Not yet: nothing is saved, so nothing is remembered.
        assertTrue(repository.correctionsWritten.isEmpty())

        viewModel.save()
        advanceUntilIdle()

        assertEquals(1, repository.writes.size)
        val remembered = repository.correctionsWritten.single()
        // Filed under what OCR read - the raw text, which the real repository normalizes into the key -
        // carrying the name the user typed. Never the other way round.
        assertEquals("Alfamrt Serpong", remembered.first)
        assertEquals("Alfamart Serpong", remembered.second)
    }

    @Test
    fun `a saved correction is applied as an editable suggestion on the next scan`() = runTest(dispatcher) {
        val repository = RecordingRepository(existing = null)
        repository.correction = MerchantCorrection(
            merchantKey = "alfamrt serpong",
            correctedMerchant = "Alfamart Serpong",
            categoryId = null
        )
        val viewModel = viewModel(repository)
        viewModel.start(1L)
        advanceUntilIdle()

        val state = viewModel.uiState.value as ExpenseReviewUiState.Editing
        assertEquals("Alfamart Serpong", state.merchant)
        // The key is still the OCR text, so correcting again files under the same entry.
        assertEquals("alfamrt serpong", state.correctionKey)
        // An amount is never taken from a correction: it belongs to this receipt.
        assertEquals(43_200L, state.amountRupiah)
    }

    private fun existingDuplicate() = Transaction(
        id = 42L,
        merchant = "Alfamart",
        amount = 43_200L,
        category = food,
        occurredAt = today.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    )

    private fun viewModel(repository: TransactionRepository) = ExpenseReviewViewModel(
        repository = repository,
        extractor = FixedDraftExtractor(),
        clock = clock
    )

    /** A draft that already carries a slightly mangled OCR merchant, as a real scan would. */
    private class FixedDraftExtractor : CaptureExtractor {
        override suspend fun extract(
            capture: Capture,
            onStep: (ExtractionStep) -> Unit
        ) = ExpenseDraft(
            merchant = "Alfamrt Serpong",
            amountRupiah = 43_200L,
            categoryId = 7L,
            occurredAt = LocalDate.of(2026, 12, 9)
                .atTime(9, 0).atZone(ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()
        )
    }

    /**
     * Answers the reads the review needs, and records the writes it must not make early.
     *
     * Deliberately narrow: every method not related to this flow throws, so a change that starts
     * reading something else during a save is caught here rather than passing silently.
     */
    private class RecordingRepository(val existing: Transaction?) : TransactionRepository {

        data class Write(val merchant: String, val amount: Long)

        val writes = mutableListOf<Write>()

        /** Pairs of (lookup key, corrected merchant) as they were handed to the repository. */
        val correctionsWritten = mutableListOf<Pair<String, String?>>()

        var correction: MerchantCorrection? = null

        override suspend fun findCapture(id: Long): Capture = Capture(
            id = id,
            sourceUri = "content://test/1",
            source = CaptureSource.PICKER,
            capturedAt = 0L,
            status = CaptureStatus.CAPTURED
        )

        override fun observeCategories(): Flow<List<Category>> = flowOf(listOf(food))

        override suspend fun findPossibleDuplicate(
            merchant: String,
            amount: Long,
            occurredAt: Long
        ): Transaction? = existing

        override suspend fun addTransaction(
            merchant: String,
            amount: Long,
            categoryId: Long,
            occurredAt: Long,
            note: String?,
            captureId: Long?
        ): Long {
            writes += Write(merchant, amount)
            return 1L
        }

        override suspend fun confirmCaptureAndForgetExtraction(captureId: Long): String? = null

        override suspend fun findMerchantCorrection(merchant: String): MerchantCorrection? = correction

        override suspend fun rememberMerchantCorrection(
            merchant: String,
            correctedMerchant: String?,
            categoryId: Long?
        ) {
            correctionsWritten += merchant to correctedMerchant
        }

        override suspend fun forgetMerchantCorrection(merchant: String) = unused()

        override fun observeMerchantCorrections(): Flow<List<MerchantCorrection>> = unused()

        override fun observeTransactions(limit: Int): Flow<List<Transaction>> = unused()

        override fun observeTransaction(id: Long): Flow<Transaction?> = unused()

        override fun observeTransactionsBetween(fromMillis: Long, toMillis: Long): Flow<List<Transaction>> =
            unused()

        override fun observeSumBetween(fromMillis: Long, toMillis: Long): Flow<Long> = unused()

        override suspend fun updateTransaction(transaction: Transaction) = unused()

        override suspend fun deleteTransaction(id: Long) = unused()

        override suspend fun deleteTransactionAndOrphanCapture(id: Long): String? = unused()

        override suspend fun captureImageUris(): List<String> = unused()

        override suspend fun discardCapture(captureId: Long): String? = unused()

        override suspend fun forgetAllCaptures(): List<String> = unused()

        override suspend fun recordCapture(
            sourceUri: String,
            source: CaptureSource,
            capturedAt: Long
        ): Long = unused()

        override suspend fun updateCaptureStatus(captureId: Long, status: CaptureStatus) = unused()

        override suspend fun saveExtraction(
            captureId: Long,
            status: CaptureStatus,
            ocrText: String?,
            structuredJson: String?,
            modelVersion: String?
        ) = unused()

        override suspend fun seedIfEmpty() = unused()

        override fun observeRecentCaptures(limit: Int): Flow<List<Capture>> = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException("not used by the review flow")

        private companion object {
            val food = Category(id = 7L, name = "Food", iconKey = "dining", colorHex = "#FF7043")
        }
    }
}
