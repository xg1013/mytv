package com.mytv.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mytv.app.data.db.DatabaseProvider
import com.mytv.app.data.repository.ChannelRepository

class SourceUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val database = DatabaseProvider.getDatabase(applicationContext)
            val repository = ChannelRepository(applicationContext, database)
            val result = repository.updateAllSources()

            when (result) {
                is ChannelRepository.UpdateResult.Success -> Result.success()
                else -> Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
