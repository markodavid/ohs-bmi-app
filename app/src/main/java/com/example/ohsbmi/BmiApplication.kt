package com.example.ohsbmi

import android.app.Application
import android.content.Context
import com.google.android.fhir.DatabaseErrorStrategy
import com.google.android.fhir.FhirEngine
import com.google.android.fhir.FhirEngineConfiguration
import com.google.android.fhir.FhirEngineProvider
import com.google.android.fhir.ServerConfiguration

class BmiApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val serverUrl = getSavedServerUrl(this)
        FhirEngineProvider.init(
            FhirEngineConfiguration(
                enableEncryptionIfSupported = false,
                databaseErrorStrategy = DatabaseErrorStrategy.RECREATE_AT_OPEN,
                serverConfiguration = ServerConfiguration(
                    baseUrl = serverUrl
                )
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "ohs_bmi_prefs"
        private const val KEY_SERVER_URL = "hapi_fhir_base_url"
        const val DEFAULT_HAPI_URL = "http://10.0.2.2:8090/fhir/"

        fun getSavedServerUrl(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_SERVER_URL, DEFAULT_HAPI_URL) ?: DEFAULT_HAPI_URL
        }

        fun saveServerUrl(context: Context, url: String) {
            val normalized = if (url.endsWith("/")) url else "$url/"
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SERVER_URL, normalized)
                .apply()
        }

        fun fhirEngine(context: Context): FhirEngine =
            FhirEngineProvider.getInstance(context.applicationContext)
    }
}
