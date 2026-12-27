package com.example.util

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.smsDataStore by preferencesDataStore(name = "sms_gateway_prefs")

data class SmsGatewayConfig(
    val endpointUrl: String = "",
    val apiKey: String = "",
    val lineNumber: String = "",
    val gatewayType: String = "CUSTOM_JSON" // CUSTOM_JSON, KAVENEGAR, MELIPAYAMAK
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && (gatewayType == "KAVENEGAR" || endpointUrl.isNotBlank())
}

class LocalSettingsStore(private val context: Context) {
    private val keyUrl = stringPreferencesKey("sms_endpoint_url")
    private val keyApiKey = stringPreferencesKey("sms_api_key")
    private val keyLine = stringPreferencesKey("sms_line_number")
    private val keyType = stringPreferencesKey("sms_gateway_type")

    val smsConfigFlow: Flow<SmsGatewayConfig> = context.smsDataStore.data.map { prefs ->
        SmsGatewayConfig(
            endpointUrl = prefs[keyUrl] ?: "",
            apiKey = prefs[keyApiKey] ?: "",
            lineNumber = prefs[keyLine] ?: "",
            gatewayType = prefs[keyType] ?: "CUSTOM_JSON"
        )
    }

    suspend fun getSmsConfig(): SmsGatewayConfig = smsConfigFlow.first()

    suspend fun saveSmsConfig(config: SmsGatewayConfig) {
        context.smsDataStore.edit { prefs ->
            prefs[keyUrl] = config.endpointUrl.trim()
            prefs[keyApiKey] = config.apiKey.trim()
            prefs[keyLine] = config.lineNumber.trim()
            prefs[keyType] = config.gatewayType
        }
    }
}
