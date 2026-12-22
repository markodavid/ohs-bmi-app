package com.example.ohsbmi.sync

import android.content.Context
import androidx.work.WorkerParameters
import com.example.ohsbmi.BmiApplication
import com.google.android.fhir.FhirEngine
import com.google.android.fhir.sync.AcceptLocalConflictResolver
import com.google.android.fhir.sync.ConflictResolver
import com.google.android.fhir.sync.DownloadWorkManager
import com.google.android.fhir.sync.FhirSyncWorker
import com.google.android.fhir.sync.download.ResourceParamsBasedDownloadWorkManager
import com.google.android.fhir.sync.upload.HttpCreateMethod
import com.google.android.fhir.sync.upload.HttpUpdateMethod
import com.google.android.fhir.sync.upload.UploadStrategy
import org.hl7.fhir.r4.model.ResourceType

class HapiFhirSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : FhirSyncWorker(appContext, workerParams) {

    override fun getDownloadWorkManager(): DownloadWorkManager {
        val prefs = applicationContext.getSharedPreferences("sync_timestamps", Context.MODE_PRIVATE)
        val timestampContext = object : ResourceParamsBasedDownloadWorkManager.TimestampContext {
            override suspend fun saveLastUpdatedTimestamp(
                resourceType: ResourceType,
                timestamp: String?
            ) {
                prefs.edit().putString(resourceType.name, timestamp).apply()
            }

            override suspend fun getLasUpdateTimestamp(resourceType: ResourceType): String? {
                return prefs.getString(resourceType.name, null)
            }
        }
        return ResourceParamsBasedDownloadWorkManager(
            syncParams = mapOf(
                ResourceType.Patient to mapOf("_count" to "50"),
                ResourceType.Observation to mapOf("_count" to "100")
            ),
            context = timestampContext
        )
    }

    override fun getConflictResolver(): ConflictResolver = AcceptLocalConflictResolver

    override fun getFhirEngine(): FhirEngine = BmiApplication.fhirEngine(applicationContext)

    override fun getUploadStrategy(): UploadStrategy =
        UploadStrategy.forBundleRequest(
            methodForCreate = HttpCreateMethod.PUT,
            methodForUpdate = HttpUpdateMethod.PATCH,
            squash = true,
            bundleSize = 100
        )
}
