package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MgmStationDto(
    val merkezId: Int? = null,
    val il: String? = null,
    val ilce: String? = null,
    val ilPlaka: Int? = null,
    val sondurumIstNo: Int? = null,
    val saatlikTahminIstNo: Int? = null,
    val gunlukTahminIstNo: Int? = null,
    val enlem: Double? = null,
    val boylam: Double? = null,
    val yukseklik: Int? = null,
    val gps: Int? = null
)

@JsonClass(generateAdapter = true)
data class MgmCurrentDto(
    val istNo: Int? = null,
    val sicaklik: Double? = null,
    val nem: Double? = null,
    val ruzgarHiz: Double? = null,
    val ruzgarYon: Double? = null,
    val aktuelBasinc: Double? = null,
    val denizeIndirgenmisBasinc: Double? = null,
    val gorus: Double? = null,
    val hadiseKodu: String? = null,
    val yagis00Now: Double? = null,
    val yagis24Saat: Double? = null,
    val denizSicaklik: Double? = null,
    val kapalilik: Double? = null,
    val karYukseklik: Double? = null,
    val veriZamani: String? = null
)

@JsonClass(generateAdapter = true)
data class MgmHourlyEnvelopeDto(
    val istNo: Int? = null,
    val merkez: String? = null,
    val tahmin: List<MgmHourlyItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class MgmHourlyItemDto(
    val tarih: String? = null,
    val hadise: String? = null,
    val sicaklik: Double? = null,
    val hissedilenSicaklik: Double? = null,
    val nem: Double? = null,
    val ruzgarYon: Double? = null,
    val ruzgarYonu: Double? = null,
    val ruzgarHiz: Double? = null,
    val ruzgarHizi: Double? = null,
    val maksimumRuzgarHiz: Double? = null,
    val yagis: Double? = null,
    val yagisOlasiligi: Double? = null,
    val yagisIhtimali: Double? = null
)

@JsonClass(generateAdapter = true)
data class MgmDailyDto(
    val istNo: Int? = null,
    val tarihGun0: String? = null,
    val tarihGun1: String? = null,
    val tarihGun2: String? = null,
    val tarihGun3: String? = null,
    val tarihGun4: String? = null,
    val tarihGun5: String? = null,
    val hadiseGun0: String? = null,
    val hadiseGun1: String? = null,
    val hadiseGun2: String? = null,
    val hadiseGun3: String? = null,
    val hadiseGun4: String? = null,
    val hadiseGun5: String? = null,
    val enDusukGun0: Double? = null,
    val enDusukGun1: Double? = null,
    val enDusukGun2: Double? = null,
    val enDusukGun3: Double? = null,
    val enDusukGun4: Double? = null,
    val enDusukGun5: Double? = null,
    val enYuksekGun0: Double? = null,
    val enYuksekGun1: Double? = null,
    val enYuksekGun2: Double? = null,
    val enYuksekGun3: Double? = null,
    val enYuksekGun4: Double? = null,
    val enYuksekGun5: Double? = null,
    val enDusukNemGun0: Double? = null,
    val enDusukNemGun1: Double? = null,
    val enDusukNemGun2: Double? = null,
    val enDusukNemGun3: Double? = null,
    val enDusukNemGun4: Double? = null,
    val enDusukNemGun5: Double? = null,
    val enYuksekNemGun0: Double? = null,
    val enYuksekNemGun1: Double? = null,
    val enYuksekNemGun2: Double? = null,
    val enYuksekNemGun3: Double? = null,
    val enYuksekNemGun4: Double? = null,
    val enYuksekNemGun5: Double? = null,
    val ruzgarHizGun0: Double? = null,
    val ruzgarHizGun1: Double? = null,
    val ruzgarHizGun2: Double? = null,
    val ruzgarHizGun3: Double? = null,
    val ruzgarHizGun4: Double? = null,
    val ruzgarHizGun5: Double? = null,
    val ruzgarYonGun0: Double? = null,
    val ruzgarYonGun1: Double? = null,
    val ruzgarYonGun2: Double? = null,
    val ruzgarYonGun3: Double? = null,
    val ruzgarYonGun4: Double? = null,
    val ruzgarYonGun5: Double? = null
)

/**
 * Helper to sanitize MGM sentinel values (-9999 / -999) into nulls.
 */
fun Double?.cleanMgm(): Double? = if (this == null || this <= -900.0 || this.isNaN()) null else this
