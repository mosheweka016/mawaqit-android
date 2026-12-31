package com.mstudio.mawaqit.data

/**
 * Reciters whose recordings are public and free to stream (everyayah.com for ayah-by-ayah,
 * mp3quran.net / archive.org for whole surahs). No server of ours is involved.
 */
data class Reciter(
    val id: String,
    val name: String,
    val style: String,
    val ayahBase: String? = null,
    val surahBase: String? = null,
    /** Surahs this reciter really has; null means all 114. */
    val surahList: List<Int>? = null
) {
    /** Verse-by-verse playback (highlight, repeat, tafsir sync) needs per-ayah files. */
    val tracksAyah: Boolean get() = ayahBase != null
    val surahCount: Int get() = surahList?.size ?: 114
    val label: String get() = if (style.isBlank()) name else "$name — $style"
}

object Reciters {
    val egypt = listOf(
        Reciter(
            "abdulbasit_murattal", "عبد الباسط عبد الصمد", "مرتل",
            ayahBase = "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r3/"
        ),
        Reciter(
            "abdulbasit_mujawwad", "عبد الباسط عبد الصمد", "مجود",
            ayahBase = "https://everyayah.com/data/Abdul_Basit_Mujawwad_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r1/"
        ),
        Reciter(
            "minshawi_murattal", "محمد صديق المنشاوي", "مرتل",
            ayahBase = "https://everyayah.com/data/Minshawy_Murattal_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/"
        ),
        Reciter(
            "minshawi_mujawwad", "محمد صديق المنشاوي", "مجود",
            ayahBase = "https://everyayah.com/data/Minshawy_Mujawwad_192kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-minshawi/r2/"
        ),
        Reciter(
            "husary", "محمود خليل الحصري", "مرتل",
            ayahBase = "https://everyayah.com/data/Husary_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/mahmoud-husary/r1/"
        ),
        Reciter(
            "banna", "محمود علي البنا", "مرتل",
            ayahBase = "https://everyayah.com/data/mahmoud_ali_al_banna_32kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/mahmoud-banna/r1/"
        ),
        Reciter(
            "tablawi", "محمد الطبلاوي", "مرتل",
            ayahBase = "https://everyayah.com/data/Mohammad_al_Tablaway_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-tablawi/r1/"
        ),
        Reciter(
            "refaat", "محمد رفعت", "مرتل",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-refaat/r1/",
            // The CDN quietly serves another reciter for the surahs he never recorded.
            surahList = listOf(
                1, 10, 11, 12, 17, 18, 19, 20, 48, 54, 55, 56, 69, 72, 73, 75, 76, 77, 78, 79,
                81, 82, 83, 85, 86, 87, 88, 89, 96, 98, 100
            )
        ),
        Reciter(
            "shahat", "الشحات محمد أنور", "مرتل",
            surahBase = "https://archive.org/download/elshahhat_-_-_-__--mohammad---anwar----128kb---mp3----quran/"
        ),
        Reciter(
            "naina", "أحمد نعينع", "مرتل",
            ayahBase = "https://everyayah.com/data/Ahmed_Neana_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/ahmad-naina/r1/"
        ),
        Reciter(
            "mustafa_ismail", "مصطفى إسماعيل", "مرتل",
            ayahBase = "https://everyayah.com/data/Mustafa_Ismail_48kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/mustafa-ismail/r2/"
        ),
        Reciter(
            "jibreel", "محمد جبريل", "مرتل",
            ayahBase = "https://everyayah.com/data/Muhammad_Jibreel_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-jibreel/r1/"
        ),
        Reciter(
            "suesy", "علي حجاج السويسي", "مرتل",
            ayahBase = "https://everyayah.com/data/Ali_Hajjaj_AlSuesy_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/ali-souissi/r1/"
        ),
        Reciter(
            "abdulkareem", "محمد عبد الكريم", "مرتل",
            ayahBase = "https://everyayah.com/data/Muhammad_AbdulKareem_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/muhammad-abdulkareem/r2/"
        )
    )

    fun byId(id: String): Reciter = egypt.firstOrNull { it.id == id } ?: egypt[0]

    fun ayahUrl(r: Reciter, surah: Int, ayah: Int): String? {
        val base = r.ayahBase ?: return null
        // Locale.US matters: an Arabic device locale would format digits as ٠١٢ and break the URL.
        return base + String.format(java.util.Locale.US, "%03d%03d", surah, ayah) + ".mp3"
    }

    fun surahUrl(r: Reciter, surah: Int): String? {
        val base = r.surahBase ?: return null
        if (surah < 1 || surah > 114) return null
        val list = r.surahList
        if (list != null && list.indexOf(surah) < 0) return null
        return base + String.format(java.util.Locale.US, "%03d", surah) + ".mp3"
    }

    fun search(query: String): List<Reciter> {
        val q = query.trim()
        if (q.isEmpty()) return egypt
        return egypt.filter { it.name.contains(q) || it.style.contains(q) }
    }
}
