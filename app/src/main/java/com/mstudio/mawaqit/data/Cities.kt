package com.mstudio.mawaqit.data

data class City(val name: String, val country: String, val lat: Double, val lng: Double, val zone: String) {
    val label: String get() = if (country == "مصر") name else "$name، $country"
}

object Cities {
    val all: List<City> = listOf(
        City("القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        City("الجيزة", "مصر", 30.0131, 31.2089, "Africa/Cairo"),
        City("الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        City("دمياط", "مصر", 31.4165, 31.8133, "Africa/Cairo"),
        City("المنصورة", "مصر", 31.0409, 31.3785, "Africa/Cairo"),
        City("طنطا", "مصر", 30.7865, 31.0004, "Africa/Cairo"),
        City("الزقازيق", "مصر", 30.5877, 31.5020, "Africa/Cairo"),
        City("بنها", "مصر", 30.4660, 31.1848, "Africa/Cairo"),
        City("كفر الشيخ", "مصر", 31.1107, 30.9388, "Africa/Cairo"),
        City("دمنهور", "مصر", 31.0341, 30.4682, "Africa/Cairo"),
        City("بورسعيد", "مصر", 31.2653, 32.3019, "Africa/Cairo"),
        City("السويس", "مصر", 29.9668, 32.5498, "Africa/Cairo"),
        City("الإسماعيلية", "مصر", 30.6043, 32.2715, "Africa/Cairo"),
        City("الفيوم", "مصر", 29.3084, 30.8428, "Africa/Cairo"),
        City("بني سويف", "مصر", 29.0661, 31.0994, "Africa/Cairo"),
        City("المنيا", "مصر", 28.0871, 30.7618, "Africa/Cairo"),
        City("أسيوط", "مصر", 27.1809, 31.1837, "Africa/Cairo"),
        City("سوهاج", "مصر", 26.5591, 31.6957, "Africa/Cairo"),
        City("قنا", "مصر", 26.1551, 32.7160, "Africa/Cairo"),
        City("الأقصر", "مصر", 25.6872, 32.6396, "Africa/Cairo"),
        City("أسوان", "مصر", 24.0889, 32.8998, "Africa/Cairo"),
        City("الغردقة", "مصر", 27.2579, 33.8116, "Africa/Cairo"),
        City("شرم الشيخ", "مصر", 27.9158, 34.3300, "Africa/Cairo"),
        City("مرسى مطروح", "مصر", 31.3543, 27.2373, "Africa/Cairo"),
        City("العريش", "مصر", 31.1316, 33.7984, "Africa/Cairo"),
        City("مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        City("المدينة المنورة", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        City("الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        City("جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        City("دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        City("أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        City("الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        City("الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        City("المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        City("مسقط", "عمان", 23.5880, 58.3829, "Asia/Muscat"),
        City("عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        City("بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        City("بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        City("الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        City("تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        City("الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        City("الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        City("طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        City("إستانبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        City("لندن", "بريطانيا", 51.5072, -0.1276, "Europe/London"),
        City("باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        City("برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        City("نيويورك", "أمريكا", 40.7128, -74.0060, "America/New_York"),
        City("تورنتو", "كندا", 43.6532, -79.3832, "America/Toronto"),
        City("سيدني", "أستراليا", -33.8688, 151.2093, "Australia/Sydney")
    )

    val default: City get() = all.first()
    fun byLabel(label: String): City = all.firstOrNull { it.label == label || it.name == label } ?: default
}
