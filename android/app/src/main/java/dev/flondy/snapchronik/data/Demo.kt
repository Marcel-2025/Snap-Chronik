package dev.flondy.snapchronik.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import dev.flondy.snapchronik.core.Core
import java.time.LocalDateTime

/** Demo-Bibliothek mit erzeugten Bildern: alles ausprobieren, ohne Fotos freizugeben. */
object Demo {
    const val ID = "demo"
    private val pal = listOf(intArrayOf(0xFFFF9A8B.toInt(), 0xFFFF6A88.toInt()), intArrayOf(0xFF4FACFE.toInt(), 0xFF00F2FE.toInt()), intArrayOf(0xFFF6D365.toInt(), 0xFFFDA085.toInt()),
        intArrayOf(0xFFA18CD1.toInt(), 0xFFFBC2EB.toInt()), intArrayOf(0xFF30CFD0.toInt(), 0xFF330867.toInt()), intArrayOf(0xFF43E97B.toInt(), 0xFF38F9D7.toInt()),
        intArrayOf(0xFFFA709A.toInt(), 0xFFFEE140.toInt()), intArrayOf(0xFF84FAB0.toInt(), 0xFF8FD3F4.toInt()))
    private val places = listOf(47.99 to 9.11, 48.78 to 9.18, 47.66 to 9.18, 48.14 to 11.58, 52.52 to 13.40, 45.64 to 10.69, 47.27 to 11.39)
    private val albums = listOf("Urlaub am Gardasee (9.–13. Juli 2019)", "Festival Stuttgart (21. Juli 2018)", "Geburtstag", "Schnee & Berge (Feb. 2021)", null, null, null)
    private var cached: LibIndex? = null

    fun index(now: LocalDateTime = LocalDateTime.now()): LibIndex {
        cached?.let { return it }
        var seed = 7L; fun rnd(): Double { seed = (seed * 16807) % 2147483647; return seed / 2147483647.0 }
        val items = (0 until 640).map { i ->
            val daysAgo = (Math.pow(rnd(), 1.6) * 365 * 7).toLong()
            val dt = now.minusDays(daysAgo).minusMinutes((rnd() * 1440).toLong())
            val d = dt.format(Core.STAMP)
            val hasLoc = rnd() < 0.55; val pl = places[(rnd() * places.size).toInt()]
            val video = rnd() < 0.15; val ov = rnd() < 0.12; val al = albums[(rnd() * albums.size).toInt()]
            val mtime = rnd() > 0.92
            MItem("d$i", "demo:$i", "Demo/IMG_${d.filter { it.isDigit() }.take(8)}_${1000 + i}.jpg", video, d, if (mtime) "mtime" else "exif",
                if (hasLoc) pl.first + (rnd() - .5) * .06 else null, if (hasLoc) pl.second + (rnd() - .5) * .08 else null,
                if (ov) "demo-overlay" else null, al, if (mtime) "none" else null, size = 1000000L + i, demo = i)
        }.sortedByDescending { it.d }
        return LibIndex(items, emptyMap(), now.format(Core.STAMP)).also { cached = it }
    }

    /** 1.2.2: Demo-Bilder in echten Formaten (hoch, quer, Panorama, quadratisch) – wie Windows. */
    fun ratio(item: MItem): Float = if (item.overlay != null) 0.8f else if (item.video) 0.5625f else floatArrayOf(0.8f, 0.5625f, 1.333f, 1.5f, 1f, 0.75f, 2.1f)[item.demo.coerceAtLeast(0) % 7]

    fun bitmap(item: MItem, w: Int): Bitmap {
        val h = (w / ratio(item)).toInt(); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        val p = pal[item.demo.coerceAtLeast(0) % pal.size]
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), p[0], p[1], Shader.TileMode.CLAMP) })
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40FFFFFF }
        for (k in 0 until 5) c.drawCircle(((k * 97 + item.size) % w).toFloat(), ((k * 53 + item.size) % h).toFloat(), w * (0.08f + k * 0.03f), paint)
        val path = android.graphics.Path().apply { moveTo(0f, h.toFloat()); var x = 0f; while (x <= w + 20) { lineTo(x, (h * 0.68 + Math.sin(x / (w / 9.0) + item.demo) * h * 0.04).toFloat()); x += w / 40f }; lineTo(w.toFloat(), h.toFloat()); close() }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (p[1] and 0x00FFFFFF) or 0x99000000.toInt() })
        return b
    }

    fun overlay(w: Int): Bitmap {
        val h = (w * 1.25).toInt(); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        val y = h * 0.62f; c.drawRect(0f, y, w.toFloat(), y + w * 0.11f, Paint().apply { color = 0x73000000 })
        c.drawText("Bester Tag ✨", w / 2f, y + w * 0.075f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; textSize = w * 0.06f; textAlign = Paint.Align.CENTER; isFakeBoldText = true })
        return b
    }

    /** Demo-Social-Daten (erfundene Namen), wie die Windows-Demo. */
    private var socialCache: List<Social.Export>? = null
    fun social(now: LocalDateTime = LocalDateTime.now()): List<Social.Export> {
        socialCache?.let { return it }
        var seed = 11L; fun rnd(): Double { seed = (seed * 16807) % 2147483647; return seed / 2147483647.0 }
        val a = listOf("lena", "max", "mia", "paul", "emma", "leon", "sofia", "noah", "hanna", "elias", "lea", "finn", "marie", "jonas", "lina", "ben"); val b = listOf(".travel", "_photo", ".mtb", "_art", ".berlin", ".food", "_92", ".music", ".outdoor", "_official")
        fun mk(n: Int, salt: Int) = (0 until n).map { i -> Core.Person(a[(i * 7 + salt) % a.size] + b[(i * 3 + salt) % b.size] + (if (i > 150) "$i" else ""), now.minusMinutes((Math.pow(rnd(), 1.4) * 6 * 525600).toLong()).format(Core.STAMP)) }.sortedByDescending { it.d }.toMutableList()
        val followers = mk(412, 1); val following = mk(380, 1).mapIndexed { i, p -> if (i % 5 == 0) p.copy(n = p.n + "_x") else p }.toMutableList()
        val names = listOf("Anna Becker", "Jonas Weber", "Laura Schmid", "Tim Fischer", "Sarah Wagner", "Lukas Hoffmann", "Julia Klein", "David Wolf")
        val fr = (0 until 186).map { i -> Core.Person(names[i % 8] + if (i >= 8) " ${i + 1}" else "", now.minusDays((rnd() * 9 * 365).toLong()).format(Core.STAMP)) }.toMutableList()
        fun th(k: String, n: Int) = (0 until n).map { i -> Social.Thread("demo/$k$i", names[i % 8], 20 + (rnd() * 900).toInt(), now.minusDays(400 + (rnd() * 1400).toLong()).format(Core.STAMP), now.minusDays((rnd() * 360).toLong()).format(Core.STAMP), (rnd() * 40).toInt(), emptyList()) }.sortedByDescending { it.last }.toMutableList()
        fun sec(cat: String, rel: String, t: String, n: Int) = Social.Section(rel, cat, t, n, "demo:$rel")
        val ig = Social.Export("insta", "instagram-demo", "demo.chronik", "Demo Chronik", now.minusDays(30).format(Core.STAMP),
            linkedMapOf("followers" to followers, "following" to following, "closeFriends" to followers.take(14).toMutableList(), "unfollowedByMe" to mk(23, 4)),
            linkedMapOf("messages" to 8420, "chats" to 24, "likes" to 12844, "comments" to 1532, "posts" to 318, "searches" to 640, "logins" to 212, "advertisers" to 1460),
            mutableListOf(sec("connections", "connections/followers_and_following/followers_1.html", "Follower", 412), sec("connections", "connections/followers_and_following/following.html", "Gefolgt", 380), sec("your_instagram_activity", "your_instagram_activity/likes/liked_posts.html", "Gefällt mir-Angaben", 12844), sec("your_instagram_activity", "your_instagram_activity/comments/post_comments_1.html", "Kommentare", 1532), sec("ads_information", "ads_information/instagram_ads_and_businesses/advertisers_using_your_activity_or_information.html", "Werbetreibende, die deine Aktivität nutzen", 1460)),
            th("i", 24))
        val fb = Social.Export("fb", "facebook-demo", "Demo Chronik", "Demo Chronik", now.minusDays(29).format(Core.STAMP),
            linkedMapOf("friends" to fr, "removedFriends" to fr.take(31).map { it.copy(n = it.n + " (alt)") }.toMutableList(), "followers" to fr.take(40).toMutableList()),
            linkedMapOf("messages" to 15230, "chats" to 18, "likes" to 4210, "comments" to 2890, "posts" to 1840, "searches" to 380, "logins" to 940, "advertisers" to 2210),
            mutableListOf(sec("connections", "connections/friends/your_friends.html", "Deine Freunde", 186), sec("your_facebook_activity", "your_facebook_activity/posts/your_posts__check_ins__photos_and_videos_1.html", "Deine Beiträge", 1840)), th("f", 18))
        return listOf(ig, fb).also { socialCache = it }
    }
    fun demoSection(x: Social.Export, s: Social.Section): Pair<Int, List<Social.Row>> { val ppl = x.people["followers"] ?: x.people["friends"]!!; return s.n to (0 until minOf(s.n, 300)).map { Social.Row(ppl[it % ppl.size].n, if (s.rel.contains("liked") || s.rel.contains("comments")) listOf("Demo-Eintrag ${it + 1}") else emptyList(), ppl[it % ppl.size].d) } }
    fun demoThread(x: Social.Export, t: Social.Thread): List<Social.Msg> { val lines = listOf("Hey, wie geht’s? 😊", "Gut und dir?", "Schau mal das Foto 📷", "Haha, genial!", "Sehen wir uns am Wochenende?", "Klar, bin dabei 👍"); val last = LocalDateTime.parse(t.last!!.replace(' ', 'T'))
        return (0 until 30).map { i -> Social.Msg(if (i % 2 == 1) x.me else t.title, lines[i % lines.size], last.minusHours(((30 - i) * 7).toLong()).format(Core.STAMP), i % 2 == 1) } }
}
