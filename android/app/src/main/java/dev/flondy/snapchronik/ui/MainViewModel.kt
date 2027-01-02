package dev.flondy.snapchronik.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.flondy.snapchronik.BuildConfig
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.core.FolderPaths
import dev.flondy.snapchronik.core.SkinConfig
import dev.flondy.snapchronik.data.Demo
import dev.flondy.snapchronik.data.LibIndex
import dev.flondy.snapchronik.data.Library
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.data.Repo
import dev.flondy.snapchronik.data.ScanProgress
import dev.flondy.snapchronik.data.Scanner
import dev.flondy.snapchronik.data.Tools
import dev.flondy.snapchronik.data.UAlbum
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.i18n.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class View(val title: String) { FEED("Fotos"), FAVS("Favoriten"), BACK("Rückblick"), CAL("Kalender"), CHRON("Chronik"), MAP("Karte"), ALBUMS("Alben"), CHECK("Prüfen"), STATS("Statistik"), SNAP("Snapchat-Daten"), SOCIAL("Social-Daten"), SHOP("Shop"), SETTINGS("Einstellungen"), MORE("Mehr") }

data class Filter(val photos: Boolean = false, val videos: Boolean = false, val sticker: Boolean = false, val place: Boolean = false, val fav: Boolean = false, val q: String = "", val album: String? = null,
                  val ualbum: String? = null, val src: String? = null, val folder: String? = null,
                  /** 1.4.6: Format „h“ = Hochformat, „q“ = Querformat */ val orient: String? = null)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repo(app)
    val tools = Tools(app)
    private val scanner = Scanner(app)
    val skins: SkinConfig = SkinConfig.parse(app.assets.open("skins.json").reader().readText())

    var libraries by mutableStateOf(repo.libraries); private set
    var libId by mutableStateOf<String?>(null); private set
    /** Alles Eingelesene; [index] zeigt davon nur, was nicht im privaten Bereich liegt. */
    private var rawIndex by mutableStateOf<LibIndex?>(null)
    /** 1.4.4: privater Bereich – Kennungen der nur in Snap Chronik ausgeblendeten Dateien (bleiben in der Galerie). */
    var hidden by mutableStateOf<Set<String>>(emptySet()); private set
    private var hidCache: Triple<Any?, Any, LibIndex?>? = null
    var index: LibIndex?
        get() {
            val r = rawIndex; val h = hidden; val t = trash; val rm = removed
            if (r == null || (h.isEmpty() && t.isEmpty() && rm.isEmpty())) return r
            val key = Triple(h, t.keys, rm)
            hidCache?.let { if (it.first === r && it.second == key) return it.third }
            val v = r.copy(items = r.items.filter { it.id !in h && it.id !in t && it.id !in rm }); hidCache = Triple(r, key, v); return v
        }
        private set(v) { rawIndex = v }
    var excludedFolders by mutableStateOf<Set<String>>(emptySet()); private set
    var folderBrowser by mutableStateOf(false)
    var favs by mutableStateOf<Set<String>>(emptySet()); private set
    var filter by mutableStateOf(Filter()); private set
    /** 1.4.6: Tagesköpfe an/aus und kompakte Kacheln */
    var timeline by mutableStateOf(repo.bool("timeline", true)); private set
    var compact by mutableStateOf(repo.bool("compact")); private set
    var list by mutableStateOf<List<MItem>>(emptyList()); private set
    var days by mutableStateOf<List<Pair<String, List<MItem>>>>(emptyList()); private set
    /** 1.4.1: alle Medien ohne ausgeblendete Ordner – gilt für Fotos, Favoriten, Kalender, Rückblick, Chronik, Karte, Alben, Bilderrahmen. */
    val visibleItems: List<MItem> get() {
        val idx = index; val ex = excludedFolders
        visCache?.let { if (it.first === idx && it.second == ex) return it.third }
        val all = idx?.items ?: emptyList()
        val v = if (ex.isEmpty()) all else all.filterNot { FolderPaths.isExcluded(it.rel, ex) }
        visCache = Triple(idx, ex, v); return v
    }
    private var visCache: Triple<Any?, Set<String>, List<MItem>>? = null
    var view by mutableStateOf(View.FEED)
    var quest by mutableStateOf(dev.flondy.snapchronik.core.Quest.State.fromJson(repo.str("quest"))); private set
    /** Zählt hoch, damit Compose neu liest (State ist veränderlich) und die Testzeit neu geprüft wird. */
    var questTick by mutableStateOf(0); private set
    var owned by mutableStateOf(repo.owned); private set
    val ent: Entitlements get() = Entitlements.of(owned + (if (BuildConfig.DEBUG && devPremium) setOf(Entitlements.PREMIUM_UNLOCK, Entitlements.PACK_ALLE) else emptySet()) +
        (if (trialOn) setOf(Entitlements.PREMIUM_UNLOCK) else emptySet()))
    /** 1.5.0: Premium-Testzeit aus der Teilen-Quest (lokal, läuft sichtbar ab). */
    val trialOn: Boolean get() = questTick >= 0 && dev.flondy.snapchronik.core.Quest.trialActive(quest, System.currentTimeMillis())
    // 1.4.1: Pro zum Testen – nur in der Test-Version (Debug-APK „dev.flondy.snap.debug“), nie im Release/AAB (BuildConfig.DEBUG = false).
    val isTestBuild: Boolean get() = BuildConfig.DEBUG
    var devPremium by mutableStateOf(BuildConfig.DEBUG && repo.bool("devPro")); private set
    fun setDevPremiumForTesting(enabled: Boolean) { devPremium = BuildConfig.DEBUG && enabled; if (BuildConfig.DEBUG) repo.setBool("devPro", devPremium) }
    var progress by mutableStateOf<ScanProgress?>(null); private set
    var toast by mutableStateOf<String?>(null)
    var previewSkin by mutableStateOf<String?>(null); private set
    var previewLeft by mutableStateOf(0); private set
    var premiumAsk by mutableStateOf<String?>(null)
    var viewer by mutableStateOf<Pair<List<MItem>, Int>?>(null)
    var slideshow by mutableStateOf(false)
    var wrappedYear by mutableStateOf<String?>(null)
    var onboarding by mutableStateOf(!repo.bool("onboarded"))

    // Einstellungen
    var skinId by mutableStateOf(repo.str("skin")); private set
    var accent by mutableStateOf(repo.str("accent")); private set
    var tile by mutableStateOf(repo.int("tile", 1)); private set
    var square by mutableStateOf(repo.bool("square")); private set
    var overlays by mutableStateOf(repo.bool("overlays", true)); private set
    var reduce by mutableStateOf(repo.bool("reduce")); private set
    var slideMs by mutableStateOf(repo.int("slideMs", 5000)); private set
    var lang by mutableStateOf(repo.str("lang") ?: I18n.lang); private set
    // 1.4.0: 8 Sprachen + Land; Auswahl einmal beim ersten Start (auch nach dem Update), später in den Einstellungen
    var country by mutableStateOf(repo.str("country") ?: I18n.country); private set
    var langAsk by mutableStateOf(!repo.bool("langChosen"))
    var drawerOpen by mutableStateOf(false)
    // 1.4.0: Feedback & Ideen, Bewertung, Über-Seite, Danke-Kaffee
    var feedbackAsk by mutableStateOf(false)
    var aboutAsk by mutableStateOf(false)
    // 1.4.2 (§8): Screenshot, Teilen-Ansicht, eigene Screenshots
    var shareOpen by mutableStateOf(false)
    var sharePre by mutableStateOf<List<String>>(emptyList())
    var shotsOpen by mutableStateOf(false)
    var shotHint by mutableStateOf<String?>(null)
    var newShots by mutableStateOf(0)
    fun openShare(pre: List<String> = emptyList()) { sharePre = pre; shareOpen = true; markUsed("share") }
    fun shotSaved(uri: String?) { if (uri == null) toast = tr("Screenshot nicht möglich") else { shotHint = uri; newShots++ } }
    fun markShotsSeen() { newShots = 0; repo.setLong("shotsSeen", System.currentTimeMillis()) }
    fun countNewShots(list: List<dev.flondy.snapchronik.core.Capture.Shot>) { val seen = repo.long("shotsSeen"); newShots = list.count { it.time > seen } }
    // 1.4.3/1.4.4: Privater Bereich. Seit 1.4.4 wird nichts mehr kopiert oder gelöscht: die Dateien bleiben in der Galerie
    // und werden nur in Snap Chronik aus allen Ansichten ausgeblendet. Ältere Tresor Einträge aus 1.4.3 bleiben sichtbar.
    var privateOpen by mutableStateOf(false)
    /** 1.4.4: Mehr Apps von Flondy Dev. */
    var moreAppsOpen by mutableStateOf(false)
    /** 1.4.5: einmaliger Hinweis, wo der private Bereich ist */
    var privHint by mutableStateOf(!repo.bool("privHintSeen")); private set
    fun privHintDone() { privHint = false; repo.setBool("privHintSeen", true) }
    var privateAsk by mutableStateOf<List<MItem>?>(null)
    var privateBusy by mutableStateOf(false)
    var privateItems by mutableStateOf<List<MItem>>(emptyList()); private set
    var privateLock by mutableStateOf(repo.bool("privateLock", true)); private set
    fun isPriv(m: MItem) = dev.flondy.snapchronik.core.Vault.isPrivate(m) || m.id in hidden
    val viewerPrivate: Boolean get() = viewer?.first?.firstOrNull()?.let { isPriv(it) } == true
    /** Mehrfachauswahl im privaten Bereich */
    var privSel by mutableStateOf<Set<String>>(emptySet())
    fun togglePrivSel(m: MItem) { privSel = if (m.id in privSel) privSel - m.id else privSel + m.id }
    fun privSelAll() { val all = privateItems.map { it.id }.toSet(); privSel = if (privSel.containsAll(all)) emptySet() else all }
    private fun privateEntries(ms: Collection<MItem>): List<dev.flondy.snapchronik.core.Vault.Entry> { val ids = ms.map { it.id }.toHashSet(); return dev.flondy.snapchronik.core.Vault.list(getApplication()).filter { "privat:" + it.id in ids } }
    private fun saveHidden(h: Set<String>) { hidden = h; libId?.takeIf { it != Demo.ID }?.let { repo.setHidden(it, h) }; cachedCounts = null }
    /** In den privaten Bereich: nur ausblenden, die Datei bleibt unverändert in der Galerie bzw. im Ordner. */
    fun privateHide(ms: List<MItem>) {
        val ids = ms.filter { !dev.flondy.snapchronik.core.Vault.isPrivate(it) }.map { it.id }.toHashSet()
        if (ids.isEmpty()) return
        saveHidden(hidden + ids)
        selected = selected - ids; fresh = fresh - ids
        viewer?.let { (l, _) -> if (l.any { it.id in ids }) { viewer = null; slideshow = false } }
        applyFilter(); reloadPrivate()
        toast = "🔒 " + tr("{0} in den privaten Bereich verschoben", ids.size) + " · " + tr("Zu finden unter 🔒 Privat")
    }
    /** Wieder in Fotos zeigen (bzw. alte 1.4.3 Tresor Kopien zurück in die Galerie legen). */
    fun privateRestore(ms: List<MItem>) { val app = getApplication<Application>(); viewModelScope.launch {
        val ids = ms.map { it.id }.toHashSet()
        val shown = hidden.count { it in ids }
        if (shown > 0) saveHidden(hidden - ids)
        val legacy = privateEntries(ms)
        val ok = if (legacy.isEmpty()) 0 else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { legacy.count { dev.flondy.snapchronik.core.Vault.restore(app, it) != null } }
        legacy.forEach { Thumbs.forget("privat:" + it.id) }
        viewer = null; slideshow = false; privSel = emptySet(); applyFilter(); reloadPrivate()
        val n = shown + ok
        toast = if (n > 0) "✓ " + tr("Wieder in Fotos") + (if (ms.size > 1) " · $n" else "") else tr("Wiederherstellen nicht möglich")
        if (ok > 0) sync()
    } }
    fun privateRestore(m: MItem) = privateRestore(listOf(m))
    fun choosePrivateLock(v: Boolean) { privateLock = v; repo.setBool("privateLock", v) }
    fun reloadPrivate() { val app = getApplication<Application>(); viewModelScope.launch {
        val h = hidden; val t = trash; val mine = (rawIndex?.items ?: emptyList()).filter { it.id in h && it.id !in t }.sortedByDescending { it.d }
        val legacy = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { dev.flondy.snapchronik.core.Vault.list(app).map { dev.flondy.snapchronik.core.Vault.toItem(app, it) } }
        privateItems = mine + legacy
    } }
    // ---------------- 1.6.0: Papierkorb ----------------
    /** Gelöschte Dateien: erst nur ausgeblendet (Kennung -> Zeitpunkt), endgültig gelöscht erst beim Leeren. */
    var trash by mutableStateOf<Map<String, Long>>(emptyMap()); private set
    /** Endgültig aus Snap Chronik entfernt, die Datei selbst liegt noch dort (PC Bibliotheken, fehlgeschlagenes Löschen). */
    var removed by mutableStateOf<Set<String>>(emptySet()); private set
    var trashOpen by mutableStateOf(false)
    var trashSel by mutableStateOf<Set<String>>(emptySet())
    /** Bestätigung: "sel" = Auswahl endgültig löschen, "all" = Papierkorb leeren */
    var trashAsk by mutableStateOf<String?>(null)
    var trashBusy by mutableStateOf(false); private set
    /** Android 11+: Galerie Dateien löscht das System erst nach Bestätigung. */
    var galleryDelete by mutableStateOf<android.content.IntentSender?>(null); private set
    private var galleryPending: List<MItem> = emptyList()
    val trashItems: List<MItem> get() { val t = trash; if (t.isEmpty()) return emptyList(); return (rawIndex?.items ?: emptyList()).filter { it.id in t }.sortedByDescending { t[it.id] ?: 0L } }
    val trashCount: Int get() = trashItems.size
    val trashCanDelete: Boolean get() = libraries.firstOrNull { it.id == libId }?.kind.let { it == "gallery" || it == "folder" }
    fun trashDays(m: MItem): Int = ((System.currentTimeMillis() - (trash[m.id] ?: System.currentTimeMillis())) / 86_400_000L).toInt().coerceAtLeast(0)
    private fun saveTrash(t: Map<String, Long>) { trash = t; libId?.takeIf { it != Demo.ID }?.let { repo.setTrash(it, t) }; cachedCounts = null }
    private fun saveRemoved(r: Set<String>) { removed = r; libId?.takeIf { it != Demo.ID }?.let { repo.setRemoved(it, r) }; cachedCounts = null }
    fun openTrash() { trashSel = emptySet(); trashOpen = true; markUsed("trash") }
    fun toggleTrashSel(m: MItem) { trashSel = if (m.id in trashSel) trashSel - m.id else trashSel + m.id }
    fun trashSelAll() { val all = trashItems.map { it.id }.toSet(); trashSel = if (trashSel.containsAll(all)) emptySet() else all }
    /** In den Papierkorb: aus allen Ansichten nehmen, die Datei bleibt bis zum Leeren unverändert. */
    fun moveToTrash(ms: List<MItem>) {
        val now = System.currentTimeMillis()
        val ids = ms.filter { !dev.flondy.snapchronik.core.Vault.isPrivate(it) && it.id !in trash }.map { it.id }
        if (ids.isEmpty()) return
        saveTrash(trash + ids.associateWith { now })
        val set = ids.toHashSet()
        selected = selected - set; fresh = fresh - set
        viewer?.let { (l, i) -> if (l.any { it.id in set }) { val rest = l.filter { it.id !in set }; viewer = if (rest.isEmpty()) null else rest to i.coerceAtMost(rest.size - 1); if (rest.isEmpty()) slideshow = false } }
        applyFilter(); if (hidden.any { it in set }) reloadPrivate()
        toast = "🗑 " + tr("{0} in den Papierkorb verschoben", ids.size)
    }
    fun moveSelectedToTrash() = moveToTrash(selectedItems())
    fun restoreFromTrash(ms: List<MItem>) {
        val ids = ms.map { it.id }.toHashSet(); val n = trash.keys.count { it in ids }
        if (n == 0) return
        saveTrash(trash - ids); trashSel = trashSel - ids; applyFilter(); reloadPrivate()
        toast = "✓ " + tr("{0} wiederhergestellt", n)
    }
    fun restoreTrashSel() = restoreFromTrash(trashItems.filter { it.id in trashSel })
    fun restoreAllTrash() = restoreFromTrash(trashItems)
    /** Endgültig löschen. Ordner direkt, Galerie mit Android Bestätigung, PC und Demo nur aus Snap Chronik entfernen. */
    fun deleteForever(ms: List<MItem>) { val app = getApplication<Application>(); val id = libId ?: return
        if (ms.isEmpty() || trashBusy) return
        trashAsk = null
        val kind = libraries.firstOrNull { it.id == id }?.kind
        if (id == Demo.ID || ms.all { it.demo >= 0 }) { finishDelete(ms, emptyList()); return }
        if (kind != "gallery" && kind != "folder") { saveRemoved(removed + ms.map { it.id }); finishDelete(emptyList(), emptyList(), kept = ms.size); return }
        trashBusy = true
        viewModelScope.launch {
            val (done, ask) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { dev.flondy.snapchronik.core.Vault.deleteOriginals(app, ms) }
            val sender = if (ask.isNotEmpty() && android.os.Build.VERSION.SDK_INT >= 30)
                runCatching { android.provider.MediaStore.createDeleteRequest(app.contentResolver, ask.map { it.second }).intentSender }.getOrNull() else null
            if (sender != null) { galleryPending = ask.map { it.first }; finishDelete(done, emptyList(), toastNow = false); galleryDelete = sender; return@launch }
            // Android 8 bis 10: direkt versuchen
            val okOld = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ask.filter { (_, u) -> runCatching { app.contentResolver.delete(u, null, null) > 0 }.getOrDefault(false) }.map { it.first } }
            finishDelete(done + okOld, ms.filter { m -> done.none { it.id == m.id } && okOld.none { it.id == m.id } })
        }
    }
    fun deleteTrashSel() = deleteForever(trashItems.filter { it.id in trashSel })
    fun emptyTrash() = deleteForever(trashItems)
    /** Rückmeldung der Android Bestätigung (Galerie). */
    fun galleryDeleteDone(ok: Boolean) {
        val p = galleryPending; galleryPending = emptyList(); galleryDelete = null
        if (ok) finishDelete(p, emptyList()) else { trashBusy = false; toast = tr("Löschen abgebrochen") }
    }
    private fun finishDelete(done: List<MItem>, failed: List<MItem>, kept: Int = 0, toastNow: Boolean = true) {
        val id = libId
        if (done.isNotEmpty()) {
            val ids = done.map { it.id }.toHashSet()
            rawIndex?.let { r -> val idx = r.copy(items = r.items.filter { it.id !in ids }); if (id != null && id != Demo.ID) repo.saveIndex(id, idx); index = idx }
            if (favs.any { it in ids }) { favs = favs - ids; if (id != null && id != Demo.ID) repo.setFavorites(id, favs) }
            if (albums.any { a -> a.items.any { it in ids } }) saveAlbums(albums.map { a -> a.copy(items = a.items.filter { it !in ids }) })
            if (hidden.any { it in ids }) saveHidden(hidden - ids)
            ids.forEach { Thumbs.forget(it) }
        }
        val gone = (done.map { it.id } + (trash.keys.filter { it in removed })).toHashSet()
        if (gone.isNotEmpty()) saveTrash(trash - gone)
        trashSel = trashSel - gone; trashBusy = false; applyFilter()
        if (toastNow) toast = when {
            failed.isNotEmpty() -> "⚠ " + tr("{0} Dateien konnten nicht gelöscht werden", failed.size)
            kept > 0 -> "✓ " + tr("{0} aus Snap Chronik entfernt, die Dateien am PC bleiben erhalten", kept)
            else -> "✓ " + tr("{0} endgültig gelöscht", done.size)
        }
    }

    var tipsAsk by mutableStateOf(false)
    // ---------------- 1.5.0: Was kann Snap Chronik?, interaktive Tipps, Speicherplatz ----------------
    var guideSeen by mutableStateOf(repo.str("guideSeen")?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()); private set
    var tipsOn by mutableStateOf(repo.bool("tipsOn", true)); private set
    var guideOpen by mutableStateOf(false)
    var storageOpen by mutableStateOf(false)
    private fun saveGuide(s: Set<String>) { guideSeen = s; repo.setStr("guideSeen", s.joinToString(",")) }
    fun markUsed(target: String) { if ("used_$target" !in guideSeen) saveGuide(guideSeen + "used_$target") }
    fun tipDone(view: String) { saveGuide(guideSeen + "tip_$view") }
    fun chooseTipsOn(v: Boolean) { tipsOn = v; repo.setBool("tipsOn", v) }
    fun resetTips() { saveGuide(guideSeen.filterNot { it.startsWith("tip_") }.toSet()); chooseTipsOn(true); toast = "💡 " + dev.flondy.snapchronik.i18n.tr("Tipps werden wieder gezeigt") }
    /** Aktuell passender Tipp (nur wenn Tipps an sind und keine andere Ebene offen ist). */
    val currentTip: dev.flondy.snapchronik.core.Guide.Entry? get() =
        if (!tipsOn || onboarding || drawerOpen || moreAppsOpen || privateOpen || frameMode || reels != null || wrappedYear != null || (privHint && view == View.FEED) || shareHint || questOpen || guideOpen || storageOpen || shareOpen || viewer != null || selecting || libraries.isEmpty()) null
        else dev.flondy.snapchronik.core.Guide.tipFor(view.name.lowercase(), guideSeen)
    /** „An diesem Tag“ für die Karte oben im Feed (nur Bilder aus früheren Jahren). */
    val onThisDay: List<MItem> get() {
        val v = visibleItems; val d = java.time.LocalDate.now().toString()
        otdCache?.let { if (it.first === v && it.second == d) return it.third }
        return dev.flondy.snapchronik.core.Guide.onThisDay(v, d).also { otdCache = Triple(v, d, it) }
    }
    private var otdCache: Triple<List<MItem>, String, List<MItem>>? = null
    var onThisDayHidden by mutableStateOf(repo.str("otdHidden") == java.time.LocalDate.now().toString()); private set
    fun hideOnThisDay() { onThisDayHidden = true; repo.setStr("otdHidden", java.time.LocalDate.now().toString()) }
    /** Sprungziel aus „Was kann Snap Chronik?“ */
    fun goGuide(target: String, act: dev.flondy.snapchronik.ui.Actions?) {
        guideOpen = false; markUsed(target)
        when (target) {
            "share" -> openShare(); "private" -> act?.openPrivate(); "quest" -> questOpen = true; "reels" -> openReels(); "frame" -> startFrame(); "storage" -> storageOpen = true; "trash" -> openTrash()
            "random" -> visibleItems.takeIf { it.isNotEmpty() }?.let { viewer = it to it.indices.random() }
            else -> View.entries.firstOrNull { it.name.lowercase() == target }?.let { view = it }
        }
    }
    // ---------------- 1.5.0: Teilen-Quest (§13) ----------------
    var questOpen by mutableStateOf(false)
    var shareHint by mutableStateOf(false)
    var welcomeAsk by mutableStateOf(false)
    var shareHints by mutableStateOf(repo.bool("shareHints", true)); private set
    var adTag by mutableStateOf(repo.bool("adTag", true)); private set
    var cardStyle by mutableStateOf(repo.str("cardStyle") ?: "std"); private set
    /** Bevorzugte Funktionen im Teilen-Text (leer = Top 3). */
    var shareFeatures by mutableStateOf(repo.str("shareFeatures")?.split(',')?.filter { it.isNotBlank() } ?: emptyList()); private set
    fun chooseShareHints(v: Boolean) { shareHints = v; repo.setBool("shareHints", v) }
    fun chooseAdTag(v: Boolean) { adTag = v; repo.setBool("adTag", v) }
    fun chooseCardStyle(v: String) { if (!dev.flondy.snapchronik.core.Quest.styleUnlocked(v, quest.xp)) { toast = "🔒 " + dev.flondy.snapchronik.i18n.tr("Wird mit einem höheren Rang frei"); return }; cardStyle = v; repo.setStr("cardStyle", v) }
    fun chooseShareFeatures(v: List<String>) { shareFeatures = v; repo.setStr("shareFeatures", v.joinToString(",")) }
    private fun saveQuest() { repo.setStr("quest", quest.toJson()); questTick++ }
    fun refreshQuest() { questTick++ }
    /** Eine Teilen-Aktion zählen (XP, Tageslimit, Erfolge, Rang, Testzeit) und Rückmeldung zeigen. */
    fun questAct(kind: String, target: String, flags: Set<String> = emptySet()) {
        val r = dev.flondy.snapchronik.core.Quest.act(quest, kind, target, flags, System.currentTimeMillis()); saveQuest()
        val tr = { k: String -> dev.flondy.snapchronik.i18n.tr(k) }
        val msg = buildList {
            if (r.counted && r.xp > 0) add("+${r.xp} XP") else if (!r.counted) add(tr("Tageslimit erreicht, morgen gibt es wieder XP"))
            r.rankUp?.let { add(dev.flondy.snapchronik.core.Quest.RANKS[it].second + " " + dev.flondy.snapchronik.i18n.tr("Neuer Rang: {0}", tr(dev.flondy.snapchronik.core.Quest.RANKS[it].first))) }
            r.newAch.firstOrNull()?.let { a -> dev.flondy.snapchronik.core.Quest.ACHIEVEMENTS.firstOrNull { it[0] == a }?.let { add(it[1] + " " + tr(it[2])) } }
            if (r.trialH > 0) add("👑 " + dev.flondy.snapchronik.i18n.tr("{0} Premium gratis", trialText(r.trialH)))
        }
        if (msg.isNotEmpty()) toast = msg.joinToString(" · ")
        if (r.rankUp != null || r.trialH > 0) confetti++
    }
    fun trialText(h: Int) = if (h % 24 == 0) dev.flondy.snapchronik.i18n.tr(if (h == 24) "1 Tag" else "{0} Tage", h / 24) else dev.flondy.snapchronik.i18n.tr("{0} Std.", h)
    fun inviteCode(): String { val c = dev.flondy.snapchronik.core.Quest.ensureCode(quest); saveQuest(); return c }
    /** Install Referrer (Stufe 1): eingeladen → einmalig 3 Tage Premium-Test. */
    fun onReferrer(referrer: String?) {
        if (quest.refHandled) return
        val code = dev.flondy.snapchronik.core.Quest.refFromReferrer(referrer, quest.refCode)
        if (code == null) { quest.refHandled = true; saveQuest(); return }
        if (dev.flondy.snapchronik.core.Quest.welcome(quest, System.currentTimeMillis()) > 0) { welcomeAsk = true; confetti++ }; saveQuest()
    }
    fun shareHintClosed(used: Boolean) { shareHint = false; if (used) dev.flondy.snapchronik.core.Quest.hintUsed(quest) else dev.flondy.snapchronik.core.Quest.hintDismissed(quest, System.currentTimeMillis()); saveQuest() }
    /** Debug-Schalter „Erfolgsmoment simulieren“ (§13): löst Bewertung oder Teilen-Hinweis aus, ohne Sperren. */
    fun simulateSuccess() { quest.hintDay = -1; quest.hintPause = 0; saveQuest(); successMoment(force = true) }
    /** Wird gesetzt, wenn das offizielle Bewertungsfenster gezeigt werden darf (MainActivity zeigt es und setzt zurück). */
    var reviewNow by mutableStateOf(false)
    fun countLaunch() { if (repo.long("firstStart") == 0L) repo.setLong("firstStart", System.currentTimeMillis()); repo.setInt("launches", repo.int("launches", 0) + 1) }
    /** Erfolgsmoment (Album angelegt, Einlesen fertig, Jahresrückblick angesehen …) – nie nach Fehlern. */
    /** §13: pro Sitzung höchstens eine Aufforderung – Bewertung hat Vorrang, sonst Teilen-Hinweis (1× pro Tag, abschaltbar). */
    private var askedThisSession = false
    fun successMoment(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (askedThisSession && !force) return
        if (dev.flondy.snapchronik.core.Core.reviewDue(now, repo.long("firstStart"), repo.int("launches", 0), repo.long("reviewAsked"))) { repo.setLong("reviewAsked", now); reviewNow = true; askedThisSession = true; return }
        if ((shareHints || force) && dev.flondy.snapchronik.core.Quest.hintDue(quest, now)) { dev.flondy.snapchronik.core.Quest.hintShown(quest, now); saveQuest(); shareHint = true; askedThisSession = true }
    }
    /** Android 13+: Sprache auch als System-„App-Sprache“ setzen (und von dort übernehmen). */
    private fun systemAppLocale(tag: String?) {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        runCatching { getApplication<Application>().getSystemService(android.app.LocaleManager::class.java).applicationLocales = if (tag == null) android.os.LocaleList.getEmptyLocaleList() else android.os.LocaleList.forLanguageTags(tag) }
    }
    private fun systemAppLocaleNow(): java.util.Locale? = if (android.os.Build.VERSION.SDK_INT < 33) null else
        runCatching { getApplication<Application>().getSystemService(android.app.LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.get(0) }.getOrNull()
    fun chooseLangCountry(l: String, c: String) {
        if (l != lang || c != country) systemAppLocale("$l-$c")
        lang = l; country = c; I18n.lang = l; I18n.country = c
        repo.setStr("lang", l); repo.setStr("country", c); repo.setBool("langChosen", true); langAsk = false; applyFilter()
    }
    // 1.1.0
    var seasonal by mutableStateOf(repo.bool("seasonal")); private set
    var transition by mutableStateOf(repo.str("transition") ?: "slide"); private set
    var frameFavs by mutableStateOf(repo.bool("frameFavs")); private set
    var frameClock by mutableStateOf(repo.bool("frameClock", true)); private set
    var frameMode by mutableStateOf(false)
    var viewerInfo by mutableStateOf(false)
    var calMonth by mutableStateOf(java.time.YearMonth.now())
    var calDay by mutableStateOf<String?>(null)
    // 1.2.0
    /** 1.4.6: immer das ganze Bild, keine Ausschnitte mehr */ var fillTiles by mutableStateOf(false); private set
    var muted by mutableStateOf(repo.bool("muted")); private set
    var volume by mutableStateOf(repo.int("volume", 100)); private set
    var home by mutableStateOf(repo.str("home")?.split(',')?.mapNotNull { it.toDoubleOrNull() }?.takeIf { it.size == 2 }?.let { it[0] to it[1] }); private set
    var social by mutableStateOf<List<dev.flondy.snapchronik.data.Social.Export>>(emptyList()); private set
    var thumbProg by mutableStateOf<Pair<Int, Int>?>(null); private set
    private var thumbJob: Job? = null

    private var scanJob: Job? = null
    private var previewJob: Job? = null

    // ---------- 1.3.0: Sortierung, Mehrfachauswahl, eigene Alben ----------
    var sort by mutableStateOf(repo.str("sort") ?: "new"); private set
    fun chooseSort(v: String) { sort = v; repo.setStr("sort", v); applyFilter() }

    var selected by mutableStateOf<Set<String>>(emptySet()); private set
    val selecting: Boolean get() = selected.isNotEmpty()
    private var selectionList: List<MItem> = emptyList()
    /** Gedrückt halten auf ein Bild/Video startet die Auswahl. */
    fun startSelect(m: MItem, l: List<MItem>) { selectionList = l; selected = selected + m.id }
    fun toggleSel(m: MItem) { selected = if (m.id in selected) selected - m.id else selected + m.id }
    // 1.4.0: gedrückt halten und ziehen markiert alle Bilder dazwischen
    var dragSelecting by mutableStateOf(false); private set
    private var dragBase: Set<String> = emptySet(); private var dragAnchor: String? = null; private var dragAdd = true; private var dragLast: String? = null
    fun dragStart(m: MItem, l: List<MItem>) {
        if (!selecting) selectionList = l
        dragBase = selected; dragAnchor = m.id; dragAdd = m.id !in selected || !selecting; dragLast = null; dragSelecting = true
        dragTo(m)
    }
    fun dragTo(m: MItem) {
        val a = dragAnchor ?: return; if (m.id == dragLast) return; dragLast = m.id
        selected = Core.dragRange(selectionList.map { it.id }, dragBase, a, m.id, dragAdd)
    }
    fun dragEnd() { dragSelecting = false; dragAnchor = null }
    fun selectAll() { val all = selectionList.map { it.id }.toSet(); selected = if (selected.containsAll(all)) emptySet() else all }
    fun toggleDaySelection(day: String) {
        val dayItems = days.firstOrNull { it.first == day }?.second.orEmpty()
        if (dayItems.isEmpty()) return
        selectionList = list
        val ids = dayItems.mapTo(LinkedHashSet()) { it.id }
        selected = if (ids.all { it in selected }) selected - ids else selected + ids
    }
    fun clearSel() { selected = emptySet() }
    fun selectedItems(): List<MItem> = (index?.items ?: emptyList()).filter { it.id in selected }
    fun favSelected() {
        val id = libId ?: return; val add = !favs.containsAll(selected)
        favs = if (add) favs + selected else favs - selected; if (id != Demo.ID) repo.setFavorites(id, favs)
        toast = (if (add) "♥ " else "♡ ") + tr("{0} Elemente", selected.size); clearSel(); applyFilter()
    }

    var albums by mutableStateOf<List<UAlbum>>(emptyList()); private set
    private var demoAlbums: List<UAlbum> = emptyList()
    var albumAsk by mutableStateOf(false)
    private fun saveAlbums(l: List<UAlbum>) { albums = l; val id = libId ?: return; if (id == Demo.ID) demoAlbums = l else repo.saveAlbums(id, l); applyFilter() }
    fun createAlbum(name: String, ids: Collection<String> = emptyList()): String {
        val a = UAlbum(System.currentTimeMillis().toString(36), name.trim().ifEmpty { tr("Neues Album") }, ids.distinct())
        saveAlbums(albums + a); return a.id
    }
    fun addSelectedTo(albumId: String) {
        val a = albums.firstOrNull { it.id == albumId } ?: return
        val add = selectionOrdered().filter { it !in a.items }
        saveAlbums(albums.map { if (it.id == albumId) it.copy(items = it.items + add) else it })
        toast = "✓ ${add.size} → ${a.name}"; clearSel(); albumAsk = false
    }
    fun newAlbumFromSelection(name: String) { successMoment(); val n = selected.size; val id = createAlbum(name, selectionOrdered()); toast = "✓ $n → ${albums.first { it.id == id }.name}"; clearSel(); albumAsk = false }
    private fun selectionOrdered(): List<String> = (selectionList.map { it.id }.filter { it in selected } + selected).distinct()
    fun removeSelectedFromAlbum() {
        val aid = filter.ualbum ?: return; val n = selected.size
        saveAlbums(albums.map { if (it.id == aid) it.copy(items = it.items - selected) else it }); toast = tr("Aus Album entfernt") + " · $n"; clearSel()
    }
    fun renameAlbum(id: String, name: String) { if (name.isNotBlank()) saveAlbums(albums.map { if (it.id == id) it.copy(name = name.trim()) else it }) }
    fun deleteAlbum(id: String) { if (filter.ualbum == id) filterBy(filter.copy(ualbum = null)); saveAlbums(albums.filter { it.id != id }) }
    fun openAlbum(id: String) {
        viewer = null; slideshow = false; clearSel()
        filterBy(Filter(ualbum = id)); view = View.FEED
    }

    // ---------- 1.3.0: Ordner laufend abgleichen (wie eine Galerie: neue/entfernte Bilder erscheinen von selbst) ----------
    // 1.3.0: Snap-Feed (senkrecht wischen wie bei TikTok): Quelle + Start-Element
    var reels by mutableStateOf<Pair<List<MItem>, String?>?>(null)
    var reelsVideosOnly by mutableStateOf(repo.bool("reelsVideosOnly", false)); private set
    fun chooseReelsVideosOnly(v: Boolean) { reelsVideosOnly = v; repo.setBool("reelsVideosOnly", v) }
    fun openReels(src: List<MItem> = list, startId: String? = null) { if (src.isNotEmpty()) { reels = src to startId; markUsed("reels") } }
    var autoSync by mutableStateOf(repo.bool("autoSync", true)); private set
    fun chooseAutoSync(v: Boolean) { autoSync = v; repo.setBool("autoSync", v); restartWatch() }
    /** Neu hinzugekommene Elemente (für das „NEU“-Zeichen). */
    var fresh by mutableStateOf<Set<String>>(emptySet()); private set
    var syncing by mutableStateOf(false); private set
    private var foreground = false
    private var watchJob: Job? = null
    private var syncJob: Job? = null
    private var observer: android.database.ContentObserver? = null
    fun onForeground() { foreground = true; sync(); restartWatch() }
    fun onBackground() { foreground = false; stopWatch() }
    private fun stopWatch() {
        watchJob?.cancel(); watchJob = null
        observer?.let { runCatching { getApplication<Application>().contentResolver.unregisterContentObserver(it) } }; observer = null
    }
    private fun restartWatch() {
        stopWatch()
        val lib = libraries.firstOrNull { it.id == libId } ?: return
        if (!foreground || !autoSync || lib.count < 0) return
        if (lib.kind == "gallery") {
            // Galerie: Android meldet jede Änderung sofort
            val h = android.os.Handler(android.os.Looper.getMainLooper())
            observer = object : android.database.ContentObserver(h) { override fun onChange(selfChange: Boolean) { syncSoon() } }
            runCatching { getApplication<Application>().contentResolver.registerContentObserver(android.provider.MediaStore.Files.getContentUri("external"), true, observer!!) }
        } else if (lib.kind == "folder" || lib.kind == "pc") {
            // Ordner/PC: kurzer Abgleich alle 20 s (nur Dateiliste, unveränderte Dateien werden nicht neu gelesen)
            watchJob = viewModelScope.launch { while (true) { delay(if (lib.kind == "pc") 30_000 else 20_000); sync() } }
        }
    }
    private var soonJob: Job? = null
    private fun syncSoon() { soonJob?.cancel(); soonJob = viewModelScope.launch { delay(1500); sync() } }
    /** Stiller Abgleich der geöffneten Bibliothek. */
    fun sync() {
        val id = libId ?: return; val lib = libraries.firstOrNull { it.id == id } ?: return
        if (id == Demo.ID || !autoSync || lib.count < 0 || scanJob?.isActive == true || syncJob?.isActive == true) return
        val prev = rawIndex ?: return
        syncJob = viewModelScope.launch {
            syncing = true
            val res = runCatching { scanner.scan(lib, prev) { } }
            syncing = false
            val idx = res.getOrNull() ?: return@launch
            if (idx === prev || libId != id) return@launch
            val (added, removed) = Core.diffIds(prev.items.map { it.id }, idx.items.map { it.id })
            repo.saveIndex(id, idx)
            libraries = libraries.map { if (it.id == id) it.copy(count = idx.items.size, scannedAt = idx.scannedAt) else it }; repo.libraries = libraries
            index = idx; cachedCounts = null; fresh = fresh + added
            if (removed.isNotEmpty()) { selected = selected - removed; if (favs.any { it in removed }) { favs = favs - removed; repo.setFavorites(id, favs) } }
            applyFilter()
            val parts = listOfNotNull(added.size.takeIf { it > 0 }?.let { "+$it " + tr("neu") }, removed.size.takeIf { it > 0 }?.let { "−$it " + tr("entfernt") }, (idx.items.size - added.size).takeIf { added.isEmpty() && removed.isEmpty() }?.let { tr("aktualisiert") })
            toast = "⟳ " + parts.joinToString(" · ")
            prefetchThumbs()
        }
    }

    init {
        // in den Android-Einstellungen („App-Sprache“) gewählt? Dann gilt diese.
        systemAppLocaleNow()?.let { loc -> if (I18n.LANGS.any { it.first == loc.language } && loc.language != lang) { lang = loc.language; repo.setStr("lang", lang); if (loc.country.length == 2) { country = loc.country; repo.setStr("country", country) } } }
        I18n.lang = lang; I18n.country = country; Motion.reduced = reduce
        libraries.filter { it.kind == "pc" }.forEach { l -> l.uri?.split('|')?.takeIf { it.size == 3 }?.let { PcLink.keys[PcLink.hostOf(it[0])] = it[1] } }
        Thumbs.cacheDir = app.filesDir.resolve("thumbs") // 1.2.0: bleibt erhalten (nicht im Cache, den Android leeren darf)
        runCatching { app.cacheDir.resolve("thumbs").deleteRecursively() }
        Ratios.init(app.filesDir)
        // 1.2.2: alte Vorschaubilder (teils Ausschnitte) entfernen – sie werden als ganze Bilder neu erzeugt
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { app.filesDir.resolve("thumbs").listFiles()?.filter { !it.name.endsWith("_w.jpg") }?.forEach { it.delete() } } }
        val want = libraries.firstOrNull { it.id == repo.str("lastLib") } ?: libraries.firstOrNull()
        if (want != null) open(want.id)
    }

    fun ownedChanged(s: Set<String>) { owned = s; repo.owned = s }

    // ---------- Bibliotheken ----------
    fun open(id: String) {
        libId = id
        index = if (id == Demo.ID) Demo.index() else repo.loadIndex(id) ?: LibIndex(emptyList())
        excludedFolders = if (id == Demo.ID) emptySet() else repo.excludedFolders(id)
        hidden = if (id == Demo.ID) emptySet() else repo.hidden(id)
        trash = if (id == Demo.ID) emptyMap() else repo.trash(id)
        removed = if (id == Demo.ID) emptySet() else repo.removed(id)
        trashSel = emptySet(); trashOpen = false
        folderBrowser = false
        favs = if (id == Demo.ID) emptySet() else repo.favorites(id)
        albums = if (id == Demo.ID) demoAlbums else repo.albums(id); selected = emptySet(); fresh = emptySet()
        if (id != Demo.ID) repo.setStr("lastLib", id)
        filter = Filter(); cachedCounts = null; applyFilter()
        if (view == View.SNAP && index?.snapData.isNullOrEmpty()) view = View.FEED
        social = if (id == Demo.ID) Demo.social() else dev.flondy.snapchronik.data.Social.fromJson(repo.loadSocial(id))
        val lib = libraries.firstOrNull { it.id == id }
        if (lib != null && lib.count < 0) scan(id) else { prefetchThumbs(); if (foreground) sync() }
        restartWatch()
    }

    fun canAddLibrary() = ent.premium || libraries.size < Entitlements.FREE_LIBRARIES

    fun addLibrary(kind: String, uri: Uri?, name: String) {
        if (!canAddLibrary()) { premiumAsk = "libraries"; return }
        val existing = libraries.firstOrNull { it.kind == kind && it.uri == uri?.toString() }
        if (existing != null) { open(existing.id); return }
        val lib = Library(System.currentTimeMillis().toString(36), name, kind, uri?.toString())
        libraries = libraries + lib; repo.libraries = libraries
        onboarding = false; repo.setBool("onboarded", true)
        open(lib.id)
    }

    fun renameLibrary(id: String, name: String) { libraries = libraries.map { if (it.id == id) it.copy(name = name) else it }; repo.libraries = libraries }
    fun removeLibrary(id: String) { repo.removeLibrary(id); libraries = repo.libraries; if (libId == id) { libraries.firstOrNull()?.let { open(it.id) } ?: run { libId = null; index = null; list = emptyList(); days = emptyList() } } }
    /** 1.2.0: PC-Bibliothek hinzufügen (Link aus „Aufs Handy“ in Snap Chronik für Windows). */
    var pcBusy by mutableStateOf(false); private set
    var pcDialog by mutableStateOf(false)
    var myLoc by mutableStateOf<Pair<Double, Double>?>(null)
    var homeAsk by mutableStateOf(false)
    fun addPc(link: String) {
        val (base, key) = PcLink.parse(link) ?: run { toast = tr("Link nicht erkannt – bitte den Link aus „Aufs Handy“ am PC eingeben."); return }
        pcBusy = true
        viewModelScope.launch {
            val libs = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { scanner.pcLibraries(base, key) } }
            pcBusy = false
            libs.onSuccess { l -> if (l.isEmpty()) toast = tr("Am PC ist noch keine Bibliothek."); for ((rid, name) in l) addLibrary("pc", Uri.parse("$base|$key|$rid"), "PC · $name") }
                .onFailure { toast = tr("PC nicht erreichbar. Gleiches WLAN? „Aufs Handy“ am PC gestartet?") }
        }
    }
    fun openDemo() { onboarding = false; repo.setBool("onboarded", true); open(Demo.ID) }

    fun scan(id: String) {
        val lib = libraries.firstOrNull { it.id == id } ?: return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            progress = ScanProgress("walk", 0, 0)
            val res = runCatching { scanner.scan(lib) { p -> progress = p } }
            progress = null
            res.onSuccess { idx ->
                repo.saveIndex(id, idx)
                idx.social?.let { js -> repo.saveSocial(id, js); recordSnapshots(dev.flondy.snapchronik.data.Social.fromJson(js)); if (libId == id) social = dev.flondy.snapchronik.data.Social.fromJson(js) }
                libraries = libraries.map { if (it.id == id) it.copy(count = idx.items.size, scannedAt = idx.scannedAt, snap = idx.snapData.isNotEmpty()) else it }; repo.libraries = libraries
                if (libId == id) { index = idx; cachedCounts = null; applyFilter() }
                if (idx.items.isNotEmpty()) successMoment()
                toast = "${dev.flondy.snapchronik.i18n.tr("Fertig!")} ${idx.items.size} · ${idx.items.count { !it.video }} ${dev.flondy.snapchronik.i18n.tr("Fotos")} · ${idx.items.count { it.video }} Videos"
                confetti++
                if (libId == id) { prefetchThumbs(); restartWatch() }
            }.onFailure { if (it !is kotlinx.coroutines.CancellationException) toast = it.message }
        }
    }
    fun stopScan() { scanJob?.cancel(); progress = null }
    var confetti by mutableStateOf(0)

    // ---------- Feed ----------
    fun filterBy(f: Filter) { filter = f; applyFilter() }
    fun openFolderBrowser() { folderBrowser = true }
    fun closeFolderBrowser() { folderBrowser = false }
    fun browseFolder(path: String) {
        val folder = FolderPaths.normalize(path)
        if (folder.isEmpty()) return
        folderBrowser = false
        filterBy(Filter(folder = folder))
        view = View.FEED
        prefetchThumbs()   // 1.4.1: Vorschaubilder dieses Ordners zuerst
    }
    fun isFolderExcluded(path: String): Boolean {
        val folder = FolderPaths.normalize(path)
        return folder.isNotEmpty() && excludedFolders.any { folder == it || folder.startsWith("$it/") }
    }
    fun isFolderExplicitlyExcluded(path: String): Boolean = FolderPaths.normalize(path) in excludedFolders
    fun toggleFolderExclusion(path: String) {
        val folder = FolderPaths.normalize(path)
        if (folder.isEmpty()) return
        val explicitlyHidden = folder in excludedFolders
        if (!explicitlyHidden && isFolderExcluded(folder)) return
        excludedFolders = if (explicitlyHidden) excludedFolders - folder else excludedFolders + folder
        val id = libId
        if (id != null && id != Demo.ID) repo.setExcludedFolders(id, excludedFolders)
        val hiddenIds = (index?.items ?: emptyList()).filter { FolderPaths.isExcluded(it.rel, excludedFolders) }.mapTo(HashSet()) { it.id }
        selected = selected - hiddenIds
        applyFilter()
    }
    fun clearFolderExclusions() {
        if (excludedFolders.isEmpty()) return
        excludedFolders = emptySet()
        val id = libId
        if (id != null && id != Demo.ID) repo.setExcludedFolders(id, emptySet())
        applyFilter()
    }
    private fun applyFilter() {
        val f = filter; val fv = favs; val ua = f.ualbum?.let { a -> albums.firstOrNull { it.id == a }?.items?.toHashSet() ?: emptySet() }
        list = (index?.items ?: emptyList()).filter { m ->
            (!FolderPaths.isExcluded(m.rel, excludedFolders) || f.folder?.let { FolderPaths.contains(m.rel, it) } == true) &&
                (f.folder == null || FolderPaths.contains(m.rel, f.folder)) &&
                (!f.photos || !m.video) && (!f.videos || m.video) && (!f.sticker || m.overlay != null) && (!f.place || m.hasLoc) && (!f.fav || m.id in fv) &&
                (f.album == null || m.album == f.album) && (ua == null || m.id in ua) && (f.src == null || m.src == f.src) &&
                (f.orient == null || Ratios.of(m).let { r -> if (f.orient == "q") r > 1.02f else r < 0.98f }) &&
                Core.matchQuery(m.day, m.video, m.overlay != null, m.hasLoc, m.id in fv, m.album, m.rel, f.q)
        }
        days = Core.sortAndGroup(list, sort, { it.d }, { it.name }, { it.size })
        list = days.flatMap { it.second }
        // 1.4.6: Zeitleiste aus = ein durchgehendes Raster ohne Tagesköpfe
        if (!timeline && list.isNotEmpty()) days = listOf("*" to list)
    }
    /** 1.4.6: neu filtern, sobald weitere Seitenverhältnisse bekannt sind (Hoch/Quer). */
    fun refilter() = applyFilter()
    fun chooseTimeline(v: Boolean) { timeline = v; repo.setBool("timeline", v); applyFilter() }
    fun chooseCompact(v: Boolean) { compact = v; repo.setBool("compact", v) }
    fun toggleFav(m: MItem) { val id = libId ?: return; favs = if (m.id in favs) favs - m.id else favs + m.id; if (id != Demo.ID) repo.setFavorites(id, favs) }

    // ---------- Einstellungen ----------
    fun chooseSkin(id: String) {
        val s = skins.byId(id) ?: return
        if (ent.canUse(s)) { stopPreview(); skinId = id; repo.setStr("skin", id); return }
        startPreview(id)
    }
    private fun startPreview(id: String) {
        previewJob?.cancel(); previewSkin = id
        previewJob = viewModelScope.launch { for (s in skins.previewSeconds downTo 1) { previewLeft = s; delay(1000) }; previewSkin = null; toast = dev.flondy.snapchronik.i18n.tr("Vorschau beendet") }
    }
    fun stopPreview() { previewJob?.cancel(); previewSkin = null }
    fun chooseAccent(v: String?) { if (v != null && !ent.allowed("accent")) { premiumAsk = "accent"; return }; accent = v; repo.setStr("accent", v) }
    fun chooseTile(v: Int) { tile = v; repo.setInt("tile", v) }
    fun chooseSquare(v: Boolean) { square = v; repo.setBool("square", v) }
    fun chooseOverlays(v: Boolean) { overlays = v; repo.setBool("overlays", v) }
    fun chooseReduce(v: Boolean) { reduce = v; Motion.reduced = v; repo.setBool("reduce", v) }
    fun chooseSlideMs(v: Int) { if (!ent.allowed("slideshowPro")) { premiumAsk = "slideshowPro"; return }; slideMs = v; repo.setInt("slideMs", v) }
    fun setLanguage(v: String) { lang = v; I18n.lang = v; repo.setStr("lang", v); applyFilter() }
    fun chooseCountry(c: String) { country = c; I18n.country = c; repo.setStr("country", c); applyFilter() }

    /** Gewählter Skin, oder bei „Saison-Design“ der Skin der Jahreszeit. */
    fun chosenSkinId(): String? = if (seasonal && ent.allowed("seasonal")) skins.seasonalSkinId(java.time.LocalDate.now().monthValue, ent) else skinId
    fun chooseSeasonal(v: Boolean) { if (v && !ent.allowed("seasonal")) { premiumAsk = "seasonal"; return }; seasonal = v; repo.setBool("seasonal", v) }
    fun chooseTransition(v: String) { if (v != "slide" && !ent.allowed("slideshowPro")) { premiumAsk = "slideshowPro"; return }; transition = v; repo.setStr("transition", v) }
    fun chooseFrameFavs(v: Boolean) { frameFavs = v; repo.setBool("frameFavs", v) }
    fun chooseFrameClock(v: Boolean) { frameClock = v; repo.setBool("frameClock", v) }
    fun startFrame() { if (!requirePremium("frame")) return; if (visibleItems.none { !it.video }) { toast = tr("Nichts gefunden."); return }; frameMode = true; markUsed("frame") }
    fun frameItems(): List<MItem> { val ph = visibleItems.filter { !it.video }; val f = if (frameFavs) ph.filter { it.id in favs } else ph; return f.ifEmpty { ph }.shuffled(java.util.Random((index?.scannedAt ?: "").hashCode().toLong())) }
    /** Fotos pro Tag (für Kalender-Wärmekarte). */
    val dayCounts: Map<String, Int> get() { if (countsKey != excludedFolders) { cachedCounts = null; countsKey = excludedFolders }; return cachedCounts ?: visibleItems.groupingBy { it.day }.eachCount().also { cachedCounts = it } }
    private var countsKey: Set<String> = emptySet()
    private var cachedCounts: Map<String, Int>? = null
    fun calendarJump(day: String) { calMonth = java.time.YearMonth.parse(day.take(7)); calDay = day; view = View.CAL }

    fun requirePremium(feature: String): Boolean { if (ent.allowed(feature)) return true; premiumAsk = feature; return false }

    // ---------- Werkzeuge ----------
    var toolProgress by mutableStateOf<Pair<Int, Int>?>(null); private set
    var dupGroups by mutableStateOf<List<List<MItem>>?>(null)
    fun repair() {
        if (!requirePremium("repair")) return
        val id = libId ?: return; val idx = index ?: return
        val items = idx.items.filter { tools.proposal(it) != null }
        viewModelScope.launch {
            val (ok, fail) = tools.repair(items) { a, b -> toolProgress = a to b }
            toolProgress = null; toast = "✓ $ok" + if (fail > 0) " · $fail ✗" else ""
            scan(id)
        }
    }
    fun sortCopy(target: Uri) {
        if (!requirePremium("sortcopy")) return
        val items = list.ifEmpty { index?.items ?: emptyList() }
        viewModelScope.launch {
            val (c, s, f) = tools.sortCopy(items, target, lang) { a, b -> toolProgress = a to b }
            toolProgress = null; toast = "✓ $c · ${s}⤼" + if (f > 0) " · $f ✗" else ""; confetti++
        }
    }
    fun findDuplicates() {
        if (!requirePremium("duplicates")) return
        val items = index?.items ?: return
        viewModelScope.launch { dupGroups = tools.duplicates(items) { a, b -> toolProgress = a to b }; toolProgress = null }
    }

    // ---------- Snapchat-Daten ----------
    fun snapJson(name: String): Any? = index?.snapData?.get(name)?.let { tools.readSnapJson(it) }?.let { runCatching { if (it.trimStart().startsWith("[")) JSONArray(it) else JSONObject(it) }.getOrNull() }

    // ---------- 1.2.0 ----------
    fun chooseFillTiles(v: Boolean) { fillTiles = v; repo.setBool("fillTiles", v) }
    fun chooseMuted(v: Boolean) { muted = v; repo.setBool("muted", v) }
    fun chooseVolume(v: Int) { volume = v.coerceIn(0, 100); if (volume > 0 && muted) chooseMuted(false); repo.setInt("volume", volume) }
    fun chooseHome(lat: Double, lon: Double) { home = lat to lon; repo.setStr("home", "$lat,$lon") }

    /** Alle fehlenden Vorschaubilder im Hintergrund erzeugen und dauerhaft speichern – beim nächsten Öffnen ist alles sofort da. */
    fun prefetchThumbs() {
        thumbJob?.cancel(); val id = libId ?: return; if (id == Demo.ID) return
        val all = index?.items ?: return
        // 1.4.1: zuerst, was gerade angezeigt wird (z. B. der gewählte Ordner), dann der Rest; 3 gleichzeitig; Pause, solange sichtbare Kacheln laden
        val shown = list; val seen = HashSet<String>(); val items = (shown + all).filter { seen.add(it.id) }
        thumbJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val missing = items.filter { !Thumbs.onDisk(it.id, 320) || Ratios.map[it.id] == null }
            if (missing.isEmpty()) return@launch
            val next = java.util.concurrent.atomic.AtomicInteger(0); val done = java.util.concurrent.atomic.AtomicInteger(0)
            kotlinx.coroutines.coroutineScope {
                repeat(3) { launch {
                    while (true) {
                        ensureActive()
                        while (Thumbs.busy.get() > 0) { kotlinx.coroutines.delay(60); ensureActive() }
                        val i = next.getAndIncrement(); if (i >= missing.size) break
                        Thumbs.ensure(getApplication(), missing[i], 320)
                        val n = done.incrementAndGet(); if (n % 12 == 0 || n == missing.size) thumbProg = n to missing.size
                    }
                } }
            }
            thumbProg = null; Ratios.save()
        }
    }

    /** Namenslisten jedes Exports merken (nur lokal), um später „neu / entfolgt“ zu zeigen. */
    private fun recordSnapshots(list: List<dev.flondy.snapchronik.data.Social.Export>) {
        val arr = runCatching { JSONArray(repo.loadSnapshots() ?: "[]") }.getOrDefault(JSONArray())
        for (x in list) {
            if (x.error != null) continue
            val key = dev.flondy.snapchronik.data.Social.snapshotKey(x); val at = x.exportedAt ?: continue
            val rec = JSONObject().put("key", key).put("at", at)
            for (k in listOf("followers", "following", "friends")) rec.put(k, JSONArray((x.people[k] ?: emptyList()).map { it.n }))
            var replaced = false
            for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); if (o.getString("key") == key && o.getString("at") == at) { arr.put(i, rec); replaced = true } }
            if (!replaced) arr.put(rec)
        }
        repo.saveSnapshots(arr.toString())
    }
    /** Vergleich mit dem vorherigen Export derselben Person: (Datum, Liste → Unterschied) oder null. */
    fun socialCompare(x: dev.flondy.snapchronik.data.Social.Export): Pair<String, Map<String, Core.Diff>>? {
        val key = dev.flondy.snapchronik.data.Social.snapshotKey(x); val at = x.exportedAt ?: return null
        val arr = runCatching { JSONArray(repo.loadSnapshots() ?: return null) }.getOrNull() ?: return null
        val all = (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.getString("key") == key }.sortedBy { it.getString("at") }
        val i = all.indexOfFirst { it.getString("at") == at }; if (i <= 0) return null
        val a = all[i - 1]; val b = all[i]
        fun l(o: JSONObject, k: String) = o.optJSONArray(k)?.let { j -> (0 until j.length()).map { j.getString(it) } } ?: emptyList()
        return a.getString("at") to listOf("followers", "following", "friends").associateWith { Core.socialDiff(l(a, it), l(b, it)) }
    }
    fun readUri(u: String): String? = runCatching { val uri = Uri.parse(u); if (uri.scheme == "http" || uri.scheme == "https") PcLink.get(u) else getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.reader().readText() } }.getOrNull()
    fun exportCsv(target: Uri, rows: List<List<String?>>) {
        if (!requirePremium("social")) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { getApplication<Application>().contentResolver.openOutputStream(target)?.use { it.write(("\uFEFF" + Core.toCsv(rows)).toByteArray()) } }.onSuccess { toast = tr("Gespeichert") }.onFailure { toast = it.message } }
    }
}
