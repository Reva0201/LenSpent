package org.umn.lensspent

import android.content.Context
import androidx.room.Room
import org.umn.lensspent.data.extraction.CaptureExtractor
import org.umn.lensspent.data.extraction.MlKitCaptureExtractor
import org.umn.lensspent.data.local.LensSpentDatabase
import org.umn.lensspent.data.local.UserPreferencesRepository
import org.umn.lensspent.data.repository.CaptureImageDeleter
import org.umn.lensspent.data.repository.OfflineTransactionRepository
import org.umn.lensspent.data.repository.TransactionRepository
import org.umn.lensspent.data.sync.ExpenseSync

/**
 * Holds the singletons the app needs: the database and the repositories built on top of it, plus the
 * store of the settings the user chose.
 *
 * Everything is lazy, so simply constructing the container costs nothing and the database file is
 * only opened the first time something actually reads or writes spending data.
 */
class AppContainer(context: Context) {

    private val applicationContext: Context = context.applicationContext

    /**
     * The settings the user chose: whether onboarding is done, their name, and their theme.
     *
     * DataStore rather than Room, because these are a handful of switches rather than rows - and the app
     * root needs two of them before it can draw its first frame.
     */
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(applicationContext)
    }

    private val database: LensSpentDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            LensSpentDatabase::class.java,
            LensSpentDatabase.Name
        )
            // Deliberately no fallbackToDestructiveMigration: spending history is user data, so a
            // missing migration must fail loudly in development instead of silently wiping the ledger.
            .addMigrations(LensSpentDatabase.Migration1To2)
            .addMigrations(LensSpentDatabase.Migration2To3)
            .build()
    }

    val expenseSync: ExpenseSync by lazy { ExpenseSync(applicationContext, database.transactionDao()) }

    val transactionRepository: TransactionRepository by lazy {
        OfflineTransactionRepository(
            transactionDao = database.transactionDao(),
            categoryDao = database.categoryDao(),
            captureDao = database.captureDao(),
            correctionDao = database.merchantCorrectionDao(),
            queueNewExpense = { expenseSync.active },
            onExpenseChanged = { expenseSync.schedule() }
        )
    }

    /**
     * Deletes a capture's image bytes once the row that owned it is gone.
     *
     * Kept out of the repository (which has no `Context`) and out of the ViewModels (which have no
     * business knowing where files live), so "confirmed/discarded/deleted receipts leave no orphan
     * photo" is one decision in one place.
     */
    val captureImageDeleter: CaptureImageDeleter = CaptureImageDeleter { uri ->
        ImageStorage.deleteReceipt(applicationContext, uri)
    }

    /**
     * The on-device extraction pipeline: ML Kit OCR and the fast-path parser. Exposing it as a [CaptureExtractor] is what keeps
     * every screen and ViewModel unaware of how many stages run behind it.
     */
    val captureExtractor: CaptureExtractor by lazy {
        MlKitCaptureExtractor(
            context = applicationContext,
            repository = transactionRepository
        )
    }
}
