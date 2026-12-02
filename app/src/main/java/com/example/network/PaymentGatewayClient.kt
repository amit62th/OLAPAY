package com.example.network

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GatewayVerificationRequest(
    val transactionRef: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val merchantUpiId: String
)

@JsonClass(generateAdapter = true)
data class GatewayVerificationResponse(
    val verified: Boolean = false,
    val status: String = "PENDING",
    val gatewayTransactionId: String? = null,
    val message: String? = null
)

interface PaymentGatewayApi {
    @POST
    suspend fun verifyPayment(
        @Url fullUrl: String,
        @Body payload: GatewayVerificationRequest
    ): Response<GatewayVerificationResponse>
}

sealed interface GatewayCheckOutcome {
    data class Verified(val gatewayTxId: String, val message: String) : GatewayCheckOutcome
    data class PendingReview(val message: String) : GatewayCheckOutcome
    data class Rejected(val reason: String) : GatewayCheckOutcome
}

class PaymentGatewayClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        })
        .build()

    private val api: PaymentGatewayApi = Retrofit.Builder()
        .baseUrl("https://api.invalid.local/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(PaymentGatewayApi::class.java)

    /**
     * Validates that any configured verification webhook URL uses HTTPS and does not target
     * loopback, private, or link-local metadata addresses (SSRF guard).
     */
    fun isValidPublicHttpsEndpoint(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase() ?: return false
            if (host == "localhost" || host.endsWith(".local")) return false
            val addr = InetAddress.getByName(host)
            !(addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Attempts genuine payment verification when an HTTPS payment gateway endpoint is configured.
     * Never simulates or fabricates a verified result if no endpoint is configured or unreachable.
     */
    suspend fun verifyTransaction(
        gatewayUrl: String,
        utrRef: String,
        amountPaise: Long,
        merchantUpiId: String
    ): GatewayCheckOutcome = withContext(Dispatchers.IO) {
        val cleanUrl = gatewayUrl.trim()
        if (cleanUrl.isEmpty()) {
            return@withContext GatewayCheckOutcome.PendingReview(
                "Submitted for payment verification. Balance updates only after genuine gateway or owner verification."
            )
        }
        if (!isValidPublicHttpsEndpoint(cleanUrl)) {
            return@withContext GatewayCheckOutcome.PendingReview(
                "Payment endpoint requires a valid public HTTPS URL. Deposit queued for manual verification."
            )
        }
        return@withContext try {
            val response = api.verifyPayment(
                fullUrl = cleanUrl,
                payload = GatewayVerificationRequest(
                    transactionRef = utrRef,
                    amountPaise = amountPaise,
                    merchantUpiId = merchantUpiId
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                when {
                    body?.verified == true && body.status.equals("VERIFIED", ignoreCase = true) -> {
                        GatewayCheckOutcome.Verified(
                            gatewayTxId = body.gatewayTransactionId ?: utrRef,
                            message = body.message ?: "Payment verified by gateway."
                        )
                    }
                    body?.status.equals("FAILED", ignoreCase = true) ||
                        body?.status.equals("REJECTED", ignoreCase = true) -> {
                        GatewayCheckOutcome.Rejected(
                            body?.message ?: "Payment reference rejected by gateway."
                        )
                    }
                    else -> {
                        GatewayCheckOutcome.PendingReview(
                            body?.message ?: "Payment awaiting gateway confirmation."
                        )
                    }
                }
            } else {
                GatewayCheckOutcome.PendingReview(
                    "Gateway returned HTTP ${response.code()}. Queued for verification."
                )
            }
        } catch (_: Exception) {
            GatewayCheckOutcome.PendingReview(
                "Gateway verification unavailable right now. Queued for owner verification."
            )
        }
    }
}
