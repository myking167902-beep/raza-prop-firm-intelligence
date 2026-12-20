package com.raza.propfirm.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface RazaApi {
    @GET("api/v1/dashboard")
    suspend fun dashboard(): DashboardDto

    @GET("api/v1/firms/{slug}")
    suspend fun firm(@Path("slug") slug: String): FirmDetailDto

    @GET("api/v1/payout-protection")
    suspend fun protection(): List<ProtectionDto>

    @GET("api/v1/changes")
    suspend fun changes(@Query("limit") limit: Int = 100): List<ChangeDto>

    @GET("api/v1/trustpilot")
    suspend fun trustpilot(): List<TrustpilotReportDto>

    @GET("api/v1/community")
    suspend fun community(@Query("limit") limit: Int = 100): List<CommunityDto>

    @GET("api/v1/notifications")
    suspend fun notifications(): List<AlertDto>

    @GET("api/v1/monitor/status")
    suspend fun monitorStatus(): MonitorStatusDto

    @GET("api/v1/sources/health")
    suspend fun sourceHealth(): List<SourceHealthDto>

    @POST("api/v1/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Int)

    @POST("api/v1/monitor/run")
    suspend fun runMonitor(@Query("kind") kind: String): RunResultDto
}

@kotlinx.serialization.Serializable
data class SourceHealthDto(
    @kotlinx.serialization.SerialName("firm_slug") val firmSlug: String = "",
    val url: String = "",
    val label: String = "",
    @kotlinx.serialization.SerialName("last_status") val lastStatus: String = "",
    @kotlinx.serialization.SerialName("last_ok_at") val lastOkAt: String? = null,
    @kotlinx.serialization.SerialName("last_error") val lastError: String? = null,
)

@kotlinx.serialization.Serializable
data class RunResultDto(
    val status: String = "",
    val checked: Int = 0,
    val failed: Int = 0,
    val changes: Int = 0,
    val stored: Int = 0,
)

object ApiFactory {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun create(baseUrl: String, apiKey: String): RazaApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                if (apiKey.isNotBlank()) builder.header("X-API-Key", apiKey)
                chain.proceed(builder.build())
            }
            .build()
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(RazaApi::class.java)
    }
}
