package com.mstudio.mawaqit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.MqTheme
import com.mstudio.mawaqit.ui.screens.AdhkarScreen
import com.mstudio.mawaqit.ui.screens.HomeScreen
import com.mstudio.mawaqit.ui.screens.QuranReaderScreen
import com.mstudio.mawaqit.ui.screens.QuranScreen
import com.mstudio.mawaqit.ui.screens.MushafScreen
import com.mstudio.mawaqit.ui.screens.HifzScreen
import com.mstudio.mawaqit.ui.screens.WirdScreen
import com.mstudio.mawaqit.ui.screens.OccasionsScreen
import com.mstudio.mawaqit.ui.screens.ReciterPickerScreen
import com.mstudio.mawaqit.ui.screens.RamadanScreen
import com.mstudio.mawaqit.ui.screens.SettingsScreen
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real screens with the real composables on the JVM (Robolectric native graphics)
 * and writes PNGs to build/shots. Used for store and social images; not a UI test.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-night-xxhdpi")
class ScreenshotTest {

    private val tafsir = mapOf(
            1 to "سورة الفاتحة سميت هذه السورة بالفاتحة؛ لأنه يفتتح بها القرآن العظيم، وتسمى المثاني؛ لأنها تقرأ في كل ركعة، ولها أسماء أخر. أبتدئ قراءة القرآن باسم الله مستعينا به، (اللهِ) علم على الرب -تبارك وتعالى- المعبود بحق دون سواه، وهو أخص أسماء الله تعالى، ولا يسمى به غيره سبحانه. (الرَّحْمَنِ) ذي الرحمة العامة الذي وسعت رحمته جميع الخلق، (الرَّحِيمِ) بالمؤمنين، وهما اسمان من أسمائه تعالى، يتضمنان إثبات صفة الرحمة لله تعالى كما يليق بجلاله.",
            2 to "(الحَمْدُ للهِ رَبِّ العَالَمِينَ) الثناء على الله بصفاته التي كلُّها أوصاف كمال، وبنعمه الظاهرة والباطنة، الدينية والدنيوية، وفي ضمنه أَمْرٌ لعباده أن يحمدوه، فهو المستحق له وحده، وهو سبحانه المنشئ للخلق، القائم بأمورهم، المربي لجميع خلقه بنعمه، ولأوليائه بالإيمان والعمل الصالح.",
            3 to "(الرَّحْمَنِ) الذي وسعت رحمته جميع الخلق، (الرَّحِيمِ)، بالمؤمنين، وهما اسمان من أسماء الله تعالى.",
            4 to "وهو سبحانه وحده مالك يوم القيامة، وهو يوم الجزاء على الأعمال. وفي قراءة المسلم لهذه الآية في كل ركعة من صلواته تذكير له باليوم الآخر، وحثٌّ له على الاستعداد بالعمل الصالح، والكف عن المعاصي والسيئات.",
            5 to "إنا نخصك وحدك بالعبادة، ونستعين بك وحدك في جميع أمورنا، فالأمر كله بيدك، لا يملك منه أحد مثقال ذرة. وفي هذه الآية دليل على أن العبد لا يجوز له أن يصرف شيئًا من أنواع العبادة كالدعاء والاستغاثة والذبح والطواف إلا لله وحده، وفيها شفاء القلوب من داء التعلق بغير الله، ومن أمراض الرياء والعجب، والكبرياء.",
            6 to "دُلَّنا، وأرشدنا، ووفقنا إلى الطريق المستقيم، وثبتنا عليه حتى نلقاك، وهو الإسلام، الذي هو الطريق الواضح الموصل إلى رضوان الله وإلى جنته، الذي دلّ عليه خاتم رسله وأنبيائه محمد صلى الله عليه وسلم، فلا سبيل إلى سعادة العبد إلا بالاستقامة عليه.",
            7 to "طريق الذين أنعمت عليهم من النبيين والصدِّيقين والشهداء والصالحين، فهم أهل الهداية والاستقامة، ولا تجعلنا ممن سلك طريق المغضوب عليهم، الذين عرفوا الحق ولم يعملوا به، وهم اليهود، ومن كان على شاكلتهم، والضالين، وهم الذين لم يهتدوا، فضلوا الطريق، وهم النصارى، ومن اتبع سنتهم. وفي هذا الدعاء شفاء لقلب المسلم من مرض الجحود والجهل والضلال، ودلالة على أن أعظم نعمة على الإطلاق هي نعمة الإسلام، فمن كان أعرف للحق وأتبع له، كان أولى بالصراط المستقيم، ولا ريب أن أصحاب رسول الله صلى الله عليه وسلم هم أولى الناس بذلك بعد الأنبياء عليهم السلام، فدلت الآية على فضلهم، وعظيم منزلتهم، رضي الله عنهم. ويستحب للقارئ أن يقول في الصلاة بعد قراءة الفاتحة: (آمين)، ومعناها: اللهم استجب، وليست آية من سورة الفاتحة باتفاق العلماء؛ ولهذا أجمعوا على عدم كتابتها في المصاحف."
    )

    @Before
    fun setUp() {

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("mawaqit", Context.MODE_PRIVATE).edit()
            .putString("theme", "dark")
            .putBoolean("entered", true)
            .putBoolean("guest", true)
            .putBoolean("inline_tafsir", true)
            .putString("name", "زائر")
            .apply()
        Store.init(ctx)
        // The tafsir sheet reads its text from the local cache, so the shot shows the real text.
        tafsir.forEach { (ayah, text) -> Store.db.saveTafsir(1, ayah, text) }
    }

    private val width = 1080
    private val height = 2340

    private fun settle() {
        repeat(6) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(200)
        }
    }

    private fun shoot(name: String, content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { MqTheme(dark = true) { content() } }
        settle()
        val view: View = activity.window.decorView
        val spec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val specH = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        view.measure(spec, specH)
        view.layout(0, 0, width, height)
        settle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun home() = shoot("1-home") {
        HomeScreen(onOpenQuran = {}, onOpenAdhkar = {}, onOpenRamadan = {}, onOpenSettings = {})
    }

    @Test
    fun reciters() = shoot("2-reciters") {
        ReciterPickerScreen(onBack = {}, onPicked = {})
    }

    @Test
    fun quran() = shoot("3-quran") {
        com.mstudio.mawaqit.data.QuranRepo.all(ApplicationProvider.getApplicationContext())
        QuranScreen(onOpenSurah = { _, _ -> }, onOpenReciters = {}, onOpenDownloads = {}, onOpenFavorites = {})
    }

    @Test
    fun reader() = shoot("4-reader") {
        QuranReaderScreen(surahNumber = 1, startAyah = 0, onBack = {}, onOpenReciters = {})
    }

    @Test
    fun adhkar() = shoot("5-adhkar") {
        AdhkarScreen(onOpenCategory = {})
    }

    @Test
    fun mushaf() = shoot("7-mushaf") {
        MushafScreen(startPage = 2, onBack = {})
    }

    @Test
    fun hifz() = shoot("9-hifz") {
        // Start from an empty list so this shot is the first-run screen.
        Store.db.hifzAll().forEach { Store.db.removeHifz(it.surah, it.from) }
        HifzScreen(onBack = {})
    }

    @Test
    fun hifzInUse() = shoot("12-hifz-in-use") {
        val day = java.time.LocalDate.now().toString()
        Store.db.hifzAll().forEach { Store.db.removeHifz(it.surah, it.from) }
        Store.db.addHifz(1, 1, 7, day)
        Store.db.reviewHifz(1, 1, day)
        Store.db.reviewHifz(1, 1, day)
        Store.db.addHifz(2, 1, 5, day)
        Store.db.addHifz(36, 1, 12, day)
        Store.db.reviewHifz(36, 1, day)
        HifzScreen(onBack = {})
    }

    @Test
    fun wirdInUse() = shoot("13-wird-in-use") {
        Store.updateWirdPlan(30)
        val day = java.time.LocalDate.now().toString()
        Store.db.markPages(day, (1..21).toList())
        WirdScreen(onBack = {})
    }

    @Test
    fun wird() = shoot("10-wird") {
        Store.updateWirdPlan(0)
        WirdScreen(onBack = {})
    }

    @Test
    fun readerEnglish() = shoot("11-reader-en") {
        com.mstudio.mawaqit.data.Store.updateShowTranslation(true)
        QuranReaderScreen(surahNumber = 1, startAyah = 0, onBack = {}, onOpenReciters = {})
    }

    @Test
    fun occasions() = shoot("14-occasions") {
        OccasionsScreen(onBack = {})
    }

    /** The picture the share button builds, saved straight from the renderer. */
    @Test
    fun ayahCard() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val ref = com.mstudio.mawaqit.data.DailyAyah.of(ctx, java.time.LocalDate.now())
            ?: com.mstudio.mawaqit.data.AyahRef(2, 255, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ", "البقرة")
        val bmp = com.mstudio.mawaqit.data.AyahShare.render(ctx, ref)
        val dir = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "15-ayah-card.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun settings() = shoot("8-settings") {
        SettingsScreen(onBack = {}, onClearData = {})
    }

    @Test
    fun ramadan() = shoot("6-ramadan") {
        RamadanScreen(onOpenSettings = {})
    }
}
