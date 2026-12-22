package com.example.data.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ProvinceSeed(
    val plate: Int,
    val name: String,
    val defaultMerkezId: Int,
    val lat: Double,
    val lon: Double
)

/**
 * Complete directory of Turkey's 81 provinces for instant search,
 * Turkish-aware matching, and foreground GPS nearest-city lookup.
 * Live district stations and exact IDs are always resolved via MGM web/merkezler.
 */
object TurkeyProvinces {
    val all: List<ProvinceSeed> = listOf(
        ProvinceSeed(1, "Adana", 90101, 37.0000, 35.3213),
        ProvinceSeed(2, "Adıyaman", 90201, 37.7648, 38.2786),
        ProvinceSeed(3, "Afyonkarahisar", 90301, 38.7507, 30.5567),
        ProvinceSeed(4, "Ağrı", 90401, 39.7191, 43.0503),
        ProvinceSeed(5, "Amasya", 90501, 40.6499, 35.8353),
        ProvinceSeed(6, "Ankara", 90601, 39.9334, 32.8597),
        ProvinceSeed(7, "Antalya", 90701, 36.8969, 30.7133),
        ProvinceSeed(8, "Artvin", 90801, 41.1828, 41.8183),
        ProvinceSeed(9, "Aydın", 90901, 37.8560, 27.8416),
        ProvinceSeed(10, "Balıkesir", 91001, 39.6484, 27.8826),
        ProvinceSeed(11, "Bilecik", 91101, 40.1451, 29.9799),
        ProvinceSeed(12, "Bingöl", 91201, 38.8855, 40.4966),
        ProvinceSeed(13, "Bitlis", 91301, 38.4006, 42.1095),
        ProvinceSeed(14, "Bolu", 91401, 40.7392, 31.6089),
        ProvinceSeed(15, "Burdur", 91501, 37.7203, 30.2908),
        ProvinceSeed(16, "Bursa", 91601, 40.1885, 29.0610),
        ProvinceSeed(17, "Çanakkale", 91701, 40.1553, 26.4142),
        ProvinceSeed(18, "Çankırı", 91801, 40.6013, 33.6134),
        ProvinceSeed(19, "Çorum", 91901, 40.5506, 34.9556),
        ProvinceSeed(20, "Denizli", 92001, 37.7765, 29.0864),
        ProvinceSeed(21, "Diyarbakır", 92101, 37.9144, 40.2306),
        ProvinceSeed(22, "Edirne", 92201, 41.6818, 26.5623),
        ProvinceSeed(23, "Elazığ", 92301, 38.6810, 39.2264),
        ProvinceSeed(24, "Erzincan", 92401, 39.7500, 39.5000),
        ProvinceSeed(25, "Erzurum", 92501, 39.9000, 41.2700),
        ProvinceSeed(26, "Eskişehir", 92601, 39.7767, 30.5206),
        ProvinceSeed(27, "Gaziantep", 92701, 37.0662, 37.3833),
        ProvinceSeed(28, "Giresun", 92801, 40.9128, 38.3895),
        ProvinceSeed(29, "Gümüşhane", 92901, 40.4386, 39.5086),
        ProvinceSeed(30, "Hakkari", 93001, 37.5833, 43.7333),
        ProvinceSeed(31, "Hatay", 93101, 36.2023, 36.1613),
        ProvinceSeed(32, "Isparta", 93201, 37.7648, 30.5566),
        ProvinceSeed(33, "Mersin", 93301, 36.8121, 34.6415),
        ProvinceSeed(34, "İstanbul", 93401, 41.0082, 28.9784),
        ProvinceSeed(35, "İzmir", 93501, 38.4237, 27.1428),
        ProvinceSeed(36, "Kars", 93601, 40.6013, 43.0975),
        ProvinceSeed(37, "Kastamonu", 93701, 41.3887, 33.7827),
        ProvinceSeed(38, "Kayseri", 93801, 38.7312, 35.4787),
        ProvinceSeed(39, "Kırklareli", 93901, 41.7333, 27.2167),
        ProvinceSeed(40, "Kırşehir", 94001, 39.1425, 34.1709),
        ProvinceSeed(41, "Kocaeli", 94101, 40.8533, 29.8815),
        ProvinceSeed(42, "Konya", 94201, 37.8746, 32.4932),
        ProvinceSeed(43, "Kütahya", 94301, 39.4167, 29.9833),
        ProvinceSeed(44, "Malatya", 94401, 38.3552, 38.3095),
        ProvinceSeed(45, "Manisa", 94501, 38.6191, 27.4289),
        ProvinceSeed(46, "Kahramanmaraş", 94601, 37.5858, 36.9371),
        ProvinceSeed(47, "Mardin", 94701, 37.3212, 40.7245),
        ProvinceSeed(48, "Muğla", 94801, 37.2153, 28.3636),
        ProvinceSeed(49, "Muş", 94901, 38.7432, 41.5064),
        ProvinceSeed(50, "Nevşehir", 95001, 38.6244, 34.7239),
        ProvinceSeed(51, "Niğde", 95101, 37.9667, 34.6833),
        ProvinceSeed(52, "Ordu", 95201, 40.9839, 37.8764),
        ProvinceSeed(53, "Rize", 95301, 41.0201, 40.5234),
        ProvinceSeed(54, "Sakarya", 95401, 40.7569, 30.3783),
        ProvinceSeed(55, "Samsun", 95501, 41.2867, 36.3300),
        ProvinceSeed(56, "Siirt", 95601, 37.9333, 41.9500),
        ProvinceSeed(57, "Sinop", 95701, 42.0231, 35.1531),
        ProvinceSeed(58, "Sivas", 95801, 39.7477, 37.0179),
        ProvinceSeed(59, "Tekirdağ", 95901, 40.9833, 27.5167),
        ProvinceSeed(60, "Tokat", 96001, 40.3167, 36.5500),
        ProvinceSeed(61, "Trabzon", 96101, 41.0015, 39.7178),
        ProvinceSeed(62, "Tunceli", 96201, 39.1079, 39.5401),
        ProvinceSeed(63, "Şanlıurfa", 96301, 37.1591, 38.7969),
        ProvinceSeed(64, "Uşak", 96401, 38.6823, 29.4082),
        ProvinceSeed(65, "Van", 96501, 38.4891, 43.4089),
        ProvinceSeed(66, "Yozgat", 96601, 39.8181, 34.8147),
        ProvinceSeed(67, "Zonguldak", 96701, 41.4564, 31.7987),
        ProvinceSeed(68, "Aksaray", 96801, 38.3687, 34.0370),
        ProvinceSeed(69, "Bayburt", 96901, 40.2552, 40.2249),
        ProvinceSeed(70, "Karaman", 97001, 37.1759, 33.2287),
        ProvinceSeed(71, "Kırıkkale", 97101, 39.8468, 33.5153),
        ProvinceSeed(72, "Batman", 97201, 37.8812, 41.1351),
        ProvinceSeed(73, "Şırnak", 97301, 37.4187, 42.4918),
        ProvinceSeed(74, "Bartın", 97401, 41.6344, 32.3375),
        ProvinceSeed(75, "Ardahan", 97501, 41.1105, 42.7022),
        ProvinceSeed(76, "Iğdır", 97601, 39.9167, 44.0333),
        ProvinceSeed(77, "Yalova", 97701, 40.6500, 29.2667),
        ProvinceSeed(78, "Karabük", 97801, 41.2061, 32.6204),
        ProvinceSeed(79, "Kilis", 97901, 36.7184, 37.1212),
        ProvinceSeed(80, "Osmaniye", 98001, 37.0742, 36.2478),
        ProvinceSeed(81, "Düzce", 98101, 40.8438, 31.1565)
    )

    fun normalizeForSearch(value: String): String =
        value
            .replace('İ', 'i')
            .replace('I', 'i')
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('Ğ', 'g')
            .replace('ü', 'u')
            .replace('Ü', 'u')
            .replace('ş', 's')
            .replace('Ş', 's')
            .replace('ö', 'o')
            .replace('Ö', 'o')
            .replace('ç', 'c')
            .replace('Ç', 'c')
            .lowercase()
            .trim()

    fun findNearest(lat: Double, lon: Double): ProvinceSeed {
        return all.minBy { haversineKm(lat, lon, it.lat, it.lon) }
    }

    fun findByName(name: String): ProvinceSeed? {
        val norm = normalizeForSearch(name)
        return all.firstOrNull { normalizeForSearch(it.name) == norm }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
