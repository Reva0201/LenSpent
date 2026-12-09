package org.umn.lensspent.data.sync

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.umn.lensspent.LensSpentApplication

class ExpenseSyncJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val runs = mutableMapOf<Int, Job>()

    override fun onStartJob(params: JobParameters): Boolean {
        val container = (application as LensSpentApplication).container
        val sync = container.expenseSync
        if (!sync.active) return false
        runs[params.jobId] = scope.launch {
            container.transactionRepository.seedIfEmpty()
            val retry = sync.synchronize()
            runs.remove(params.jobId)
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runs.remove(params.jobId)?.cancel()
        return (application as LensSpentApplication).container.expenseSync.active
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
