package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface MgmApiService {

    @GET("web/merkezler")
    suspend fun searchProvince(
        @Query("il") province: String
    ): List<MgmStationDto>

    @GET("web/merkezler")
    suspend fun searchDistrict(
        @Query("il") province: String,
        @Query("ilce") district: String
    ): List<MgmStationDto>

    @GET("web/merkezler/ililcesi")
    suspend fun getDistrictsOfProvince(
        @Query("il") province: String
    ): List<MgmStationDto>

    @GET("web/sondurumlar")
    suspend fun getCurrentByMerkezId(
        @Query("merkezid") merkezId: Int
    ): List<MgmCurrentDto>

    @GET("web/sondurumlar")
    suspend fun getCurrentByStationNo(
        @Query("istno") istNo: Int
    ): List<MgmCurrentDto>

    @GET("web/tahminler/saatlik")
    suspend fun getHourlyForecast(
        @Query("istno") istNo: Int
    ): List<MgmHourlyEnvelopeDto>

    @GET("web/tahminler/gunluk")
    suspend fun getDailyForecast(
        @Query("istno") istNo: Int
    ): List<MgmDailyDto>

    companion object {
        private const val BASE_URL = "https://servis.mgm.gov.tr/"

        fun createMoshi(): Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        fun create(moshi: Moshi = createMoshi()): MgmApiService {
            val mgmHeadersInterceptor = Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Origin", "https://www.mgm.gov.tr")
                    .header("Referer", "https://www.mgm.gov.tr/")
                    .header("Accept", "application/json, text/plain, */*")
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    )
                    .build()
                chain.proceed(request)
            }

            val okHttp = OkHttpClient.Builder()
                .addInterceptor(mgmHeadersInterceptor)
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(MgmApiService::class.java)
        }
    }
}
