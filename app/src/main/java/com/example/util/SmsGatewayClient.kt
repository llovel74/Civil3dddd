package com.example.util

import com.example.model.SmsDeliveryStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SmsSendResult(
    val status: SmsDeliveryStatus,
    val gatewayResponse: String
)

class SmsGatewayClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun sendSms(
        config: SmsGatewayConfig,
        recipientPhone: String,
        message: String
    ): SmsSendResult = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext SmsSendResult(
                status = SmsDeliveryStatus.NOT_CONFIGURED,
                gatewayResponse = "سامانه پیامک هنوز تنظیم نشده است. از بخش تنظیمات پیامک، کلید API و آدرس سرویس را وارد کنید."
            )
        }

        val cleanPhone = toEnglishDigits(recipientPhone).filter { it.isDigit() }
        if (cleanPhone.length < 10) {
            return@withContext SmsSendResult(
                status = SmsDeliveryStatus.FAILED,
                gatewayResponse = "شماره موبایل گیرنده معتبر نیست."
            )
        }

        return@withContext try {
            val request = when (config.gatewayType) {
                "KAVENEGAR" -> {
                    val url = "https://api.kavenegar.com/v1/${config.apiKey}/sms/send.json"
                    val form = FormBody.Builder()
                        .add("receptor", cleanPhone)
                        .add("message", message)
                        .apply {
                            if (config.lineNumber.isNotBlank()) add("sender", config.lineNumber)
                        }
                        .build()
                    Request.Builder().url(url).post(form).build()
                }
                else -> {
                    val json = JSONObject().apply {
                        put("to", cleanPhone)
                        put("receptor", cleanPhone)
                        put("message", message)
                        put("text", message)
                        if (config.lineNumber.isNotBlank()) {
                            put("from", config.lineNumber)
                            put("sender", config.lineNumber)
                        }
                    }
                    val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                    Request.Builder()
                        .url(config.endpointUrl)
                        .addHeader("Authorization", "Bearer ${config.apiKey}")
                        .addHeader("x-api-key", config.apiKey)
                        .post(body)
                        .build()
                }
            }

            client.newCall(request).execute().use { response ->
                val respText = response.body?.string()?.take(350).orEmpty()
                if (response.isSuccessful) {
                    SmsSendResult(
                        status = SmsDeliveryStatus.SENT,
                        gatewayResponse = "کد ${response.code}: ارسال موفق"
                    )
                } else {
                    SmsSendResult(
                        status = SmsDeliveryStatus.FAILED,
                        gatewayResponse = "خطای سرور (${response.code}): $respText"
                    )
                }
            }
        } catch (e: Exception) {
            SmsSendResult(
                status = SmsDeliveryStatus.FAILED,
                gatewayResponse = "خطای اتصال: ${e.localizedMessage ?: "نامشخص"}"
            )
        }
    }
}
