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
    val surahCount: Int = 114
) {
    /** Verse-by-verse playback (highlight, repeat, tafsir sync) needs per-ayah files. */
    val tracksAyah: Boolean get() = ayahBase != null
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
            surahCount = 31
        ),
        Reciter(
            "shahat", "الشحات محمد أنور", "مرتل",
            surahBase = "https://archive.org/download/elshahhat_-_-_-__--mohammad---anwar----128kb---mp3----quran/"
        ),
        Reciter(
            "naina", "أحمد نعينع", "مرتل",
            ayahBase = "https://everyayah.com/data/Ahmed_Neana_128kbps/",
            surahBase = "https://cdn.mp3quran.net/audio/ahmad-naina/r1/"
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
        return base + String.format(java.util.Locale.US, "%03d", surah) + ".mp3"
    }

    fun search(query: String): List<Reciter> {
        val q = query.trim()
        if (q.isEmpty()) return egypt
        return egypt.filter { it.name.contains(q) || it.style.contains(q) }
    }
}
