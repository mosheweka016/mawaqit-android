package com.mstudio.mawaqit.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One supplication: the words, and (for the daily list) a short meaning and where it comes from. */
data class Dua(val title: String, val text: String, val meaning: String = "", val source: String = "")

/**
 * Ramadan season: dates, the fasting day's times, and the text content the section shows.
 *
 * Everything hangs off the Hijri calendar the app already uses (plus the user's Hijri offset),
 * so the day numbers match the calendar screen. The season window is a week before Ramadan up to
 * Eid day; outside it nothing Ramadan-related is shown anywhere in the app.
 */
object Ramadan {
    const val HIJRI_YEAR = 1448

    /** 1 Ramadan in the app's Hijri calendar, before the user's ±day offset. */
    private val rawStart: LocalDate get() = Hijri.rawFirstOfMonth(HIJRI_YEAR, 9)
    private val rawDays: Int get() = Hijri.rawMonthLength(HIJRI_YEAR, 9)

    /** Minutes before Fajr that count as imsak. */
    const val IMSAK_BEFORE_FAJR = 10

    /** How long before iftar the reminder fires. */
    const val IFTAR_REMINDER = 20

    /** How long before imsak the suhoor reminder fires. */
    const val SUHOOR_REMINDER = 30

    /** Taraweeh starts this many minutes after Isha. */
    const val TARAWEEH_AFTER_ISHA = 20

    /** 1 Ramadan (as the app's Hijri calendar sees it, before the user's offset). */
    val start: LocalDate get() = rawStart

    val seasonStart: LocalDate get() = rawStart.minusDays(7)
    val seasonEnd: LocalDate get() = rawStart.plusDays(rawDays.toLong())

    /** Today shifted into the app's Hijri calendar (the user may move it by a day). */
    private fun shifted(today: LocalDate): LocalDate = today.plusDays(Store.hijriOffset.toLong())

    fun inSeason(today: LocalDate): Boolean {
        val d = shifted(today)
        return !d.isBefore(seasonStart) && !d.isAfter(seasonEnd)
    }

    /** 0 before Ramadan, 1..30 inside it, days+1 on Eid, bigger after. */
    fun dayNumber(today: LocalDate): Int =
        (ChronoUnit.DAYS.between(rawStart, shifted(today)) + 1).toInt()

    fun isFastingDay(today: LocalDate): Boolean = dayNumber(today) in 1..rawDays

    fun isEid(today: LocalDate): Boolean = dayNumber(today) == rawDays + 1

    /** The section stays in the tab bar, but it only opens from this date. */
    val openDate: LocalDate get() = LocalDate.of(2027, 1, 7)

    fun isOpen(today: LocalDate): Boolean = !today.isBefore(openDate)

    /** Days left before the section opens (0 once it is open). */
    fun daysToOpen(today: LocalDate): Int =
        ChronoUnit.DAYS.between(today, openDate).coerceAtLeast(0).toInt()

    /** True after Eid: the month is behind us and the section shows the next one. */
    fun isOver(today: LocalDate): Boolean = dayNumber(today) > rawDays + 1

    /** Days until the next Ramadan starts (0 on its first day). */
    fun daysToNext(today: LocalDate): Int =
        ChronoUnit.DAYS.between(shifted(today), Hijri.rawFirstOfMonth(HIJRI_YEAR + 1, 9)).toInt()

    fun daysLeft(today: LocalDate): Int = (dayNumber(today) - 1).coerceAtLeast(0)

    fun daysRemaining(today: LocalDate): Int = (rawDays - dayNumber(today) + 1).coerceAtLeast(0)

    fun totalDays(): Int = rawDays

    /** The last ten nights: 21..30. */
    fun inLastTen(today: LocalDate): Boolean = dayNumber(today) in 21..rawDays

    /** Odd nights of the last ten, the ones most likely to be Laylat al-Qadr. */
    fun isOddNight(today: LocalDate): Boolean {
        val d = dayNumber(today)
        return d in 21..rawDays && d % 2 == 1
    }

    // --- the fasting day, from the same prayer times the rest of the app uses ---

    fun times(today: LocalDate): PrayerSet = Store.todaySet(today)

    fun imsakHour(today: LocalDate): Double = times(today).fajr - IMSAK_BEFORE_FAJR / 60.0

    fun iftarHour(today: LocalDate): Double = times(today).maghrib

    fun taraweehHour(today: LocalDate): Double {
        val isha = times(today).isha
        return if (isha.isNaN()) Double.NaN else isha + TARAWEEH_AFTER_ISHA / 60.0
    }

    /** Seconds until [hour] today (negative once it has passed). */
    fun secondsUntil(now: java.time.LocalDateTime, hour: Double): Long {
        if (hour.isNaN()) return Long.MIN_VALUE
        val target = now.toLocalDate().atStartOfDay().plusSeconds(Math.round(hour * 3600.0))
        return java.time.Duration.between(now, target).seconds
    }

    // --- the daily Quran wird (a full khatma across the month) ---

    /** Which juz the plan says he should be at by today, 1..30. */
    fun targetJuz(today: LocalDate): Int {
        val d = dayNumber(today).coerceIn(1, rawDays)
        val done = Math.ceil(30.0 * d / rawDays).toInt()
        return done.coerceIn(1, 30)
    }

    fun suggestedJuz(today: LocalDate, finished: Int): Int =
        (finished + 1).coerceIn(1, 30)

    // --- sadaqah idea of the day ---

    private val sadaqahIdeas = listOf(
        "سقاية ماء — قربة ماء في الشارع أو في المسجد",
        "إفطار صائم — وجبة أو تمر للي بيفطر",
        "صدقة على طفل محتاج — ملابس أو لعبة",
        "مساعدة أم في البيت من غير ما تطلب",
        "اتصال بقريب مقطوع — دي صدقة وصلِة رحم",
        "صدقة سر — حاجة صغيرة محدش يعرفها غيرك",
        "تصدّق بجزء من مصروفك النهاردة",
        "اطعم عصفور أو كلب في الشارع",
        "سامح حد زعّلك — دي صدقة قلب",
        "ادعُ لحد محتاج من غير ما يقولك",
        "صدقة على طالب علم — كتاب أو مصروف",
        "زور مريض أو اطمن على واحد كبير",
        "صدقة جارية — ساهم في حاجة بتفضل",
        "اطبع مصحف أو ادّي مصحف لحد",
        "فطّر عامل نظافة أو سواق في الشارع",
        "صدقة على أرملة أو يتيم في عيلتك",
        "علّم حد حاجة ينفعه بيها",
        "صلّح بين اتنين متخاصمين",
        "صدقة على جار محتاج من غير ما تحرجه",
        "تبرع بملابس مش محتاجها",
        "اطعم حد جعان في السر",
        "ساعد طالب في مذاكرته",
        "صدقة على مسجد أو جمعية خير",
        "افطر عيلتك وادعي لهم",
        "اتصدق بمبلغ صغير كل يوم بدل مرة واحدة",
        "اطمن على جارك الكبير واشتري له حاجة",
        "ساهم في تفطير مسافر أو غريب",
        "صدقة على حيوان محتاج علاج",
        "ادّي من وقتك لحد محتاج يسمعه",
        "صدقة ختام الشهر — زكاة فطر لو قدرت"
    )

    fun sadaqahIdea(today: LocalDate): String {
        val i = (dayNumber(today) - 1).coerceAtLeast(0) % sadaqahIdeas.size
        return sadaqahIdeas[i]
    }

    // --- content: Ramadan adhkar (item 5) ---

    val adhkar: List<Dua> = listOf(
        Dua(
            "دعاء الصيام عند الإفطار",
            "اللهم لك صمت وعلى رزقك أفطرت",
            "يعني: صمت طاعة ليك، وبالرزق اللي رزقتني بفطر.",
            "رواه أبو داود"
        ),
        Dua(
            "دعاء بعد الإفطار",
            "ذهب الظمأ وابتلت العروق وثبت الأجر إن شاء الله",
            "يعني: العطش راح، والجسم ارتوى، والأجر باقي عند الله.",
            "رواه أبو داود — حسن"
        ),
        Dua(
            "دعاء ليلة القدر",
            "اللهم إنك عفو تحب العفو فاعف عني",
            "يعني: اطلب من الله الصفح والتجاوز عن التقصير، لأن ده أحب ما يُسأل في الليلة دي.",
            "رواه الترمذي وقال حسن صحيح"
        ),
        Dua(
            "دعاء الصائم عند فطره",
            "إن للصائم عند فطره دعوة لا تُرد",
            "يعني: اغتنم لحظة الفطر بالدعاء لنفسك ولأهلك وللمسلمين.",
            "رواه ابن ماجه"
        ),
        Dua(
            "دعاء العشر الأواخر",
            "اللهم بلّغنا ليلة القدر وأعنّا على قيامها إيمانًا واحتسابًا",
            "يعني: اطلب من الله إنه يوفقك تقوم الليلة المباركة راجيًا ثوابه.",
            ""
        ),
        Dua(
            "دعاء عند السحور",
            "اللهم بارك لنا في سحورنا وأعنّا على صيام نهارنا",
            "يعني: بركة في الأكل البسيط ده، وقوة على الصيام.",
            ""
        )
    )

    // --- content: a short daily du'a with its meaning (item 13) ---

    val dailyDuas: List<Dua> = listOf(
        Dua("دعاء خير الدارين", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            "تسأل الله خير الدنيا وخير الآخرة والنجاة من النار.", "البقرة ٢٠١"),
        Dua("دعاء الهدى والتقى", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
            "هداية للطريق الصح، وخوف من الله، وعفة عن الحرام، وغنى عن الناس.", "رواه مسلم"),
        Dua("دعاء العون على العبادة", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            "قوة على الذكر والشكر وإتقان العبادة، لأن الإنسان لوحده مش قادر.", "رواه أبو داود"),
        Dua("دعاء الهم والحزن", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ وَالْعَجْزِ وَالْكَسَلِ وَالْبُخْلِ وَالْجُبْنِ وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            "استعاذة من ثمانية أشياء: ضيق النفس، والحزن، والضعف، والكسل، والبخل، والخوف، وثقل الدين، وظلم الناس.", "رواه البخاري"),
        Dua("دعاء يونس", "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            "اعتراف بالذنب مع توحيد الله، وهي دعوة ما دعا بها مكروب إلا فُرّج عنه.", "الأنبياء ٨٧"),
        Dua("دعاء شرح الصدر", "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",
            "سعة في النفس وتيسير في الأمر، دعوة موسى عليه السلام.", "طه ٢٥-٢٦"),
        Dua("دعاء العلم والرزق", "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
            "علم ينفع، ورزق حلال، وعمل يقبله الله.", "رواه ابن ماجه"),
        Dua("دعاء التوكل", "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            "كفاية من الله وتوكل عليه في كل أمر.", "التوبة ١٢٩"),
        Dua("دعاء الثبات", "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ",
            "ثبات على الهداية، ورحمة من عند الله.", "آل عمران ٨"),
        Dua("دعاء المغفرة للوالدين", "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
            "مغفرة لك ولوالديك وللمؤمنين يوم القيامة.", "إبراهيم ٤١"),
        Dua("دعاء الجنة والنجاة من النار", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ",
            "طلب الجنة والاستعاذة من النار، وهو من أنفع ما يُسأل.", "رواه أبو داود"),
        Dua("دعاء القبول", "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ",
            "طلب قبول العمل، وهو دعاء إبراهيم بعد بناء الكعبة.", "البقرة ١٢٧")
    )
}
