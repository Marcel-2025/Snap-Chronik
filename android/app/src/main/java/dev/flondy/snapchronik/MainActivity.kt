package dev.flondy.snapchronik

import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.lifecycleScope
import dev.flondy.snapchronik.core.ShareQr
import dev.flondy.snapchronik.core.Capture
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.documentfile.provider.DocumentFile
import dev.flondy.snapchronik.billing.BillingManager
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private lateinit var billing: BillingManager

    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                .recoverCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = DocumentFile.fromTreeUri(this, uri)?.name ?: tr("Ordner")
            vm.addLibrary("folder", uri, name)
        }
    }
    private val pickTarget = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }; vm.sortCopy(uri) }
    }
    private val askGallery = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) vm.addLibrary("gallery", null, tr("Handy-Galerie")) else vm.toast = tr("Ohne Freigabe kann die Galerie nicht gelesen werden.")
    }

    // 1.4.3: Privater Bereich – Displaysperre vor dem Öffnen. Seit 1.4.4 werden keine Originale mehr gelöscht.
    private val unlockPrivate = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) vm.privateOpen = true else vm.toast = tr("Privater Bereich bleibt gesperrt")
    }

    private fun openPrivate() {
        val km = getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager
        @Suppress("DEPRECATION") val i = if (vm.privateLock && km.isDeviceSecure) km.createConfirmDeviceCredentialIntent(tr("Privater Bereich"), tr("Zum Öffnen entsperren")) else null
        if (i != null) runCatching { unlockPrivate.launch(i) }.onFailure { vm.privateOpen = true } else vm.privateOpen = true
    }

    private fun movePrivate(items: List<dev.flondy.snapchronik.data.MItem>) = vm.privateHide(items)

    // 1.2.0: CSV speichern und „Mein Standort“ auf der Karte
    private var csvRows: List<List<String?>> = emptyList()
    private val saveCsv = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> if (uri != null) vm.exportCsv(uri, csvRows) }
    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) locate() else locateFallback() }
    @android.annotation.SuppressLint("MissingPermission")
    private fun locate() {
        val lm = getSystemService(LOCATION_SERVICE) as android.location.LocationManager
        val last = runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()
        if (last != null) { vm.myLoc = last.latitude to last.longitude; return }
        val prov = runCatching { lm.getProviders(true).firstOrNull { it == android.location.LocationManager.NETWORK_PROVIDER } ?: lm.getProviders(true).firstOrNull() }.getOrNull() ?: return locateFallback()
        if (Build.VERSION.SDK_INT >= 30) lm.getCurrentLocation(prov, null, mainExecutor) { l -> if (l != null) vm.myLoc = l.latitude to l.longitude else locateFallback() }
        else @Suppress("DEPRECATION") lm.requestSingleUpdate(prov, { l -> vm.myLoc = l.latitude to l.longitude }, mainLooper)
    }
    private fun locateFallback() { vm.home?.let { vm.myLoc = it } ?: run { vm.toast = tr("Standort nicht verfügbar") + " – " + tr("Heimatort festlegen") ; vm.homeAsk = true } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        billing = BillingManager(this, vm.owned) { vm.ownedChanged(it) }
        billing.connect()
        if (savedInstanceState == null) vm.countLaunch()
        if (savedInstanceState == null && !vm.quest.refHandled) readInstallReferrer()
        if (intent.hasExtra("devPremium")) vm.setDevPremiumForTesting(intent.getBooleanExtra("devPremium", false))
        val actions = Actions(
            pickFolder = { pickFolder.launch(null) },
            addGallery = {
                if (!vm.canAddLibrary()) vm.premiumAsk = "libraries"
                else askGallery.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.ACCESS_MEDIA_LOCATION)
                else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.ACCESS_MEDIA_LOCATION))
            },
            pickTarget = { if (vm.requirePremium("sortcopy")) pickTarget.launch(null) },
            buy = { billing.purchase(this, it) },
            restore = { billing.refresh(); vm.toast = tr("Käufe wiederherstellen") + " ✓" },
            manageSubs = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions?package=$packageName"))) },
            openUri = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) },
            saveCsv = { name, rows -> if (vm.requirePremium("social")) { csvRows = rows; saveCsv.launch(name.replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".csv") } },
            myLocation = { if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) locate() else askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            shareMany = { ms -> runCatching {
                val uris = ArrayList(ms.filter { it.demo < 0 && !it.uri.startsWith("http") }.map { Uri.parse(it.uri) })
                if (uris.isEmpty()) return@runCatching
                startActivity(Intent.createChooser(Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
                    type = if (ms.all { it.video }) "video/*" else if (ms.none { it.video }) "image/*" else "*/*"
                    if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0]) else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, null)) } },
            sendMail = { subject, body -> runCatching { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply { putExtra(Intent.EXTRA_EMAIL, arrayOf(dev.flondy.snapchronik.core.Core.FEEDBACK_MAIL)); putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, body) }) }.onFailure { vm.toast = dev.flondy.snapchronik.core.Core.FEEDBACK_MAIL } },
            rateApp = { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))) }.onFailure { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))) } },
            shareApp = { vm.openShare() },
            // 1.4.2 (§8): Screenshot des App-Fensters → Bilder/Flondy/Snap Chronik
            screenshot = { lifecycleScope.launch {
                vm.shotHint = null; kotlinx.coroutines.delay(120)
                val bmp = Capture.grab(this@MainActivity)
                val uri = bmp?.let { b -> withContext(Dispatchers.IO) { Capture.savePng(this@MainActivity, b) } }
                vm.shotSaved(uri?.toString())
            } },
            shareTo = { target, text, uris -> shareTo(target, text, uris) },
            openPrivate = { openPrivate() },
            movePrivate = { movePrivate(it) },
            openGallery = { runCatching { startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*") }) }.onFailure { vm.shotsOpen = true } },
            requestReview = {
                // offizielles In-App-Bewertungsfenster von Google Play (zeigt Google nur, wenn es passt – kein eigenes Ja/Nein davor)
                runCatching {
                    val rm = com.google.android.play.core.review.ReviewManagerFactory.create(this)
                    rm.requestReviewFlow().addOnCompleteListener { t -> if (t.isSuccessful) rm.launchReviewFlow(this, t.result) }
                }
            },
            share = { m -> runCatching { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = if (m.video) "video/*" else "image/*"; putExtra(Intent.EXTRA_STREAM, Uri.parse(m.uri)); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, null)) } },
        )
        // 1.4.3: Solange der private Bereich zu sehen ist, keine Bildschirmfotos und kein Vorschaubild in „Zuletzt verwendet“
        lifecycleScope.launch {
            androidx.compose.runtime.snapshotFlow { vm.privateOpen || vm.viewerPrivate }.collect { sec ->
                if (sec) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        setContent {
            val bs by billing.state.collectAsState()
            LaunchedEffect(bs.message) { bs.message?.let { vm.toast = it; billing.consumeMessage() } }
            LaunchedEffect(bs.thanks) { if (bs.thanks > 0) vm.confetti++ }
            LaunchedEffect(vm.reviewNow) { if (vm.reviewNow) { vm.reviewNow = false; actions.requestReview() } }
            App(vm, bs, actions)
        }
    }

    /** 1.4.2/1.5.0: Teilen an ein Ziel (WhatsApp, WhatsApp-Status, Instagram-/Facebook-Story, Facebook, X, Telegram, TikTok, Snapchat, Threads, E-Mail, Link kopieren, Mehr …). Nicht installierte Ziele zeigt die Ansicht gar nicht. */
    private fun shareTo(target: String, text: String, uris: List<Uri>) {
        val grant = Intent.FLAG_GRANT_READ_URI_PERMISSION
        val mime = when { uris.isEmpty() -> "text/plain"; uris.all { contentResolver.getType(it)?.startsWith("video") == true || it.toString().endsWith(".mp4") } -> "video/*"; uris.any { contentResolver.getType(it)?.startsWith("video") == true || it.toString().endsWith(".mp4") } -> "*/*"; else -> "image/*" }
        fun send(pkg: String?): Intent = Intent(if (uris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
            type = mime; putExtra(Intent.EXTRA_TEXT, text); putExtra(Intent.EXTRA_SUBJECT, "Snap Chronik")
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0]) else if (uris.size > 1) putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            if (uris.isNotEmpty()) { addFlags(grant); clipData = android.content.ClipData.newUri(contentResolver, "Snap Chronik", uris[0]).also { c -> uris.drop(1).forEach { c.addItem(android.content.ClipData.Item(it)) } } }
            if (pkg != null) setPackage(pkg)
        }
        fun installed(p: String) = runCatching { packageManager.getPackageInfo(p, 0); true }.getOrDefault(false)
        fun copyText() = (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Snap Chronik", text))
        /** Offizieller „Share to Story“-Intent (Instagram/Facebook); ohne Bild normales Teilen. */
        fun story(action: String, pkg: String) {
            val bg = uris.firstOrNull()
            if (bg != null) { grantUriPermission(pkg, bg, grant)
                startActivity(Intent(action).apply { setDataAndType(bg, if (mime == "video/*") "video/*" else "image/*"); addFlags(grant); setPackage(pkg); putExtra("content_url", ShareQr.link("play", "story")) }) }
            else startActivity(send(pkg))
            copyText()
        }
        runCatching {
            when (target) {
                "copy" -> copyText()
                "wa" -> startActivity(send(if (installed("com.whatsapp")) "com.whatsapp" else "com.whatsapp.w4b"))
                "wa_status" -> { copyText(); vm.toast = "🟢 " + dev.flondy.snapchronik.i18n.tr("In WhatsApp „Mein Status“ wählen. Der Text ist kopiert."); startActivity(send(if (installed("com.whatsapp")) "com.whatsapp" else "com.whatsapp.w4b")) }
                "tg" -> startActivity(send("org.telegram.messenger"))
                "tt" -> startActivity(send(if (installed("com.zhiliaoapp.musically")) "com.zhiliaoapp.musically" else "com.ss.android.ugc.trill"))
                "ig", "ig_story" -> story("com.instagram.share.ADD_TO_STORY", "com.instagram.android")
                // Facebook-Story braucht eine Facebook-App-ID (Meta-Konto) – ohne ID normales Teilen an Facebook, Nutzer wählt dort „Story“
                "fb", "fb_story" -> { copyText(); startActivity(send("com.facebook.katana")) }
                "x" -> startActivity(send("com.twitter.android"))
                "snap" -> { copyText(); startActivity(send("com.snapchat.android")) }
                "threads" -> startActivity(send("com.instagram.barcelona"))
                "mail" -> startActivity(Intent.createChooser(send(null).apply { selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")) }, null))
                else -> startActivity(Intent.createChooser(send(null), null))
            }
        }.onFailure { runCatching { startActivity(Intent.createChooser(send(null), null)) } }
    }

    /** 1.5.0 (§13, Stufe 1): Einladungscode aus dem Google-Play-Install-Referrer lesen (einmalig, ohne Server). */
    private fun readInstallReferrer() = runCatching {
        val c = com.android.installreferrer.api.InstallReferrerClient.newBuilder(this).build()
        c.startConnection(object : com.android.installreferrer.api.InstallReferrerStateListener {
            override fun onInstallReferrerSetupFinished(code: Int) {
                val ref = if (code == com.android.installreferrer.api.InstallReferrerClient.InstallReferrerResponse.OK) runCatching { c.installReferrer.installReferrer }.getOrNull() else null
                runOnUiThread { if (code != com.android.installreferrer.api.InstallReferrerClient.InstallReferrerResponse.SERVICE_DISCONNECTED) vm.onReferrer(ref) }
                runCatching { c.endConnection() }
            }
            override fun onInstallReferrerServiceDisconnected() {}
        })
    }

    override fun onStart() { super.onStart(); vm.onForeground(); lifecycleScope.launch { val l = withContext(Dispatchers.IO) { Capture.list(this@MainActivity) }; vm.countNewShots(l) } }
    override fun onStop() {
        // 1.4.3: Privater Bereich schließt beim Verlassen der App (beim nächsten Öffnen wieder entsperren)
        if (!isChangingConfigurations && (vm.privateOpen || vm.viewerPrivate) && !vm.privateBusy) { if (vm.viewerPrivate) vm.viewer = null; vm.privateOpen = false }
        vm.onBackground(); dev.flondy.snapchronik.ui.Ratios.save(); super.onStop() }
    override fun onDestroy() { billing.end(); super.onDestroy() }
}
