package com.mstudio.mawaqit.data

/**
 * Tawasheeh and ibtihalat (religious chants) from Egypt's munshids.
 *
 * Only recordings whose rights have expired in Egypt are listed here: the munshid died more than
 * 50 years ago (Law 160/2002, art. 160) and the recording itself is out of term. Every item keeps
 * the munshid's name and the source next to it, and the streams stay on archive.org rather than
 * being copied into the app.
 */
data class Tawsheeh(
    val id: String,
    val title: String,
    val munshid: String,
    val years: String,
    val url: String,
    val source: String = "أرشيف الإنترنت (archive.org)"
)

object Tawasheeh {
    /** Shown under the section title. */
    const val NOTE =
        "تسجيلات لمنشدين مضى على وفاتهم أكثر من خمسين سنة، وحقوقها منتهية في مصر. التسجيلات بتشتغل من أرشيف الإنترنت مباشرة."

    val all: List<Tawsheeh> = listOf(
        Tawsheeh(
            id = "ali_mahmoud_aghla",
            title = "أغلى الأماني ليلة القدر",
            munshid = "الشيخ علي محمود",
            years = "1878 – 1946",
            url = "https://archive.org/download/1_20191208_201912/%D8%A3%D8%BA%D9%84%D9%89%20%D8%A7%D9%84%D8%A3%D9%85%D8%A7%D9%86%D9%8A%20%D9%84%D9%8A%D9%84%D8%A9%20%D8%A7%D9%84%D9%82%D8%AF%D8%B1.mp3"
        ),
        Tawsheeh(
            id = "ali_mahmoud_badr",
            title = "أهلاً ببدر التمام",
            munshid = "الشيخ علي محمود",
            years = "1878 – 1946",
            url = "https://archive.org/download/1_20191208_201912/%D8%A3%D9%87%D9%84%D8%A7%D9%8B%20%D8%A8%D8%A8%D8%AF%D8%B1%20%D8%A7%D9%84%D8%AA%D9%85%D8%A7%D9%85.mp3"
        ),
        Tawsheeh(
            id = "fashni_mukhtar",
            title = "يا أيها المختار من خير الورى",
            munshid = "الشيخ طه الفشني",
            years = "1900 – 1971",
            url = "https://archive.org/download/Sheikh-Taha-Al-Fashni-Ibtihalat/%D9%8A%D8%A3%D9%8A%D9%87%D8%A7%20%D8%A7%D9%84%D9%85%D8%AE%D8%AA%D8%A7%D8%B1%20%20%20%D8%B7%D9%87%20%D8%A7%D9%84%D9%81%D8%B4%D9%86%D9%8A%20%20%20%D8%A7%D8%A8%D8%AA%D9%87%D8%A7%D9%84%D8%A7%D8%AA.mp3"
        ),
        Tawsheeh(
            id = "fashni_ilahi",
            title = "إلهي إن يكن ذنبي عظيما",
            munshid = "الشيخ طه الفشني",
            years = "1900 – 1971",
            url = "https://archive.org/download/Sheikh-Taha-Al-Fashni-Ibtihalat/%D8%A5%D9%84%D9%87%D9%8A%20%D8%A5%D9%86%20%D9%8A%D9%83%D9%86%20%D8%B0%D9%86%D8%A8%D9%8A%20%D8%B9%D8%B8%D9%8A%D9%85%D8%A7%20%20%20%D8%B7%D9%87%20%D8%A7%D9%84%D9%81%D8%B4%D9%86%D9%8A%20%20%20%D8%A7%D8%A8%D8%AA%D9%87%D8%A7%D9%84%D8%A7%D8%AA.mp3"
        ),
        Tawsheeh(
            id = "behtimi_rahilin",
            title = "يا راحلين إلى منى بقيادي",
            munshid = "الشيخ كامل يوسف البهتيمي",
            years = "1922 – 1969",
            url = "https://archive.org/download/20231009_20231009_2023/206%20s%2017%20%D8%A7%D9%84%D8%B4%D9%8A%D8%AE%20%D9%83%D8%A7%D9%85%D9%84%20%D9%8A%D9%88%D8%B3%D9%81%20%D8%A7%D9%84%D8%A8%D9%87%D8%AA%D9%8A%D9%85%D9%8A%20%D8%A7%D8%A8%D8%AA%D9%87%D8%A7%D9%84%20%D9%8A%D8%A7%D8%B1%D8%A7%D8%AD%D9%84%D9%8A%D9%86%20%D8%A7%D9%84%D9%89%20%D9%85%D9%86%D9%89%20%D8%A8%D9%82%D9%8A%D8%A7%D8%AF%D9%8A.mp3"
        ),
        Tawsheeh(
            id = "behtimi_fajr",
            title = "ابتهالات الفجر / رسول الله نورك قد تجلى",
            munshid = "الشيخ كامل يوسف البهتيمي",
            years = "1922 – 1969",
            url = "https://archive.org/download/20231009_20231009_2023/194%20s%205%20%D8%A7%D9%84%D8%B4%D9%8A%D8%AE%20%D9%83%D8%A7%D9%85%D9%84%20%D9%8A%D9%88%D8%B3%D9%81%20%D8%A7%D9%84%D8%A8%D9%87%D8%AA%D9%8A%D9%85%D9%8A%20%D8%A7%D8%A8%D8%AA%D9%87%D8%A7%D9%84%D8%A7%D8%AA%20%D8%A7%D9%84%D9%81%D8%AC%D8%B1.mp3"
        ),
        Tawsheeh(
            id = "naqshabandi_allah_ya_allah",
            title = "الله يا الله",
            munshid = "الشيخ سيد النقشبندي",
            years = "1920 – 1976",
            url = "https://archive.org/download/Sama3almelouk_yahoo_20160525/%D8%A7%D9%84%D9%84%D9%87%20%D9%8A%D8%A7%20%D8%A7%D9%84%D9%84%D9%87.mp3"
        ),
        Tawsheeh(
            id = "naqshabandi_aghib",
            title = "أغيب",
            munshid = "الشيخ سيد النقشبندي",
            years = "1920 – 1976",
            url = "https://archive.org/download/Sama3almelouk_yahoo_20160525/%D8%A3%D8%BA%D9%8A%D8%A8.mp3"
        )
    )

    /** Items grouped by munshid, in the order they appear above. */
    val byMunshid: List<Pair<String, List<Tawsheeh>>> = all
        .groupBy { it.munshid }
        .map { (munshid, items) -> munshid to items }
}
