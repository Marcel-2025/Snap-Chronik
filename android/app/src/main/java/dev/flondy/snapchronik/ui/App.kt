package dev.flondy.snapchronik.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import dev.flondy.snapchronik.ui.screens.Btn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Language
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.data.Demo
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.screens.AlbumsScreen
import dev.flondy.snapchronik.ui.screens.BackScreen
import dev.flondy.snapchronik.ui.screens.CheckScreen
import dev.flondy.snapchronik.ui.screens.ChronScreen
import dev.flondy.snapchronik.ui.screens.FeedScreen
import dev.flondy.snapchronik.ui.screens.FolderBrowserDialog
import dev.flondy.snapchronik.ui.screens.MapScreen
import dev.flondy.snapchronik.ui.screens.MoreScreen
import dev.flondy.snapchronik.ui.screens.Onboarding
import dev.flondy.snapchronik.ui.screens.PremiumAskDialog
import dev.flondy.snapchronik.ui.screens.SettingsScreen
import dev.flondy.snapchronik.ui.screens.ShopScreen
import dev.flondy.snapchronik.ui.screens.SnapScreen
import dev.flondy.snapchronik.ui.screens.StatsScreen
import dev.flondy.snapchronik.ui.screens.Viewer
import dev.flondy.snapchronik.ui.screens.WrappedStory
import kotlin.random.Random

/** Was nur die Activity kann (Ordnerauswahl, Berechtigungen, Käufe). */
data class Actions(
    val pickFolder: () -> Unit = {}, val addGallery: () -> Unit = {}, val pickTarget: () -> Unit = {}, val buy: (String) -> Unit = {},
    val restore: () -> Unit = {}, val manageSubs: () -> Unit = {}, val openUri: (String) -> Unit = {}, val share: (MItem) -> Unit = {}, val shareMany: (List<MItem>) -> Unit = {},
    val saveCsv: (String, List<List<String?>>) -> Unit = { _, _ -> }, val myLocation: () -> Unit = {},
    /** 1.4.0 */ val sendMail: (String, String) -> Unit = { _, _ -> }, val rateApp: () -> Unit = {}, val shareApp: () -> Unit = {}, val requestReview: () -> Unit = {},
    /** 1.4.2 (§8) */ val screenshot: () -> Unit = {}, val shareTo: (String, String, List<android.net.Uri>) -> Unit = { _, _, _ -> }, val openGallery: () -> Unit = {},
    /** 1.4.3 Privater Bereich */ val openPrivate: () -> Unit = {}, val movePrivate: (List<MItem>) -> Unit = {},
)
val LocalActions = staticCompositionLocalOf { Actions() }

/** 1.4.3: ein Schritt im Zurück Verlauf */
data class NavKey(val view: View, val ualbum: String?, val album: String?, val folder: String?, val src: String?)

fun viewIcon(v: View): ImageVector = when (v) {
    View.FEED -> Icons.Filled.GridView; View.FAVS -> Icons.Filled.Favorite; View.CAL -> Icons.Filled.Event; View.BACK -> Icons.Filled.History; View.CHRON -> Icons.Filled.CalendarMonth; View.MAP -> Icons.Filled.Map
    View.ALBUMS -> Icons.Filled.Collections; View.CHECK -> Icons.Filled.FactCheck; View.STATS -> Icons.Filled.BarChart; View.SNAP -> Icons.AutoMirrored.Filled.Chat; View.SOCIAL -> androidx.compose.material.icons.Icons.Filled.Groups
    View.SHOP -> Icons.Filled.ShoppingCart; View.SETTINGS -> Icons.Filled.Settings; View.MORE -> Icons.Filled.MoreHoriz
}

@Composable
fun App(vm: MainViewModel, bs: BillingState, actions: Actions) {
    val skin = vm.skins.effective(vm.chosenSkinId(), vm.ent, isSystemInDarkTheme(), vm.previewSkin)
    val pal = skin.pal(if (vm.ent.premium && vm.previewSkin == null) vm.accent else null)
    androidx.compose.runtime.CompositionLocalProvider(LocalActions provides actions) {
        SnapTheme(pal) {
            BoxWithConstraints(Modifier.fillMaxSize().background(pal.bg)) {
                val wide = maxWidth >= 600.dp
                val dens = androidx.compose.ui.platform.LocalDensity.current; val ins = appInsets()
                val tallScreen = maxHeight - with(dens) { (ins.getTop(dens) + ins.getBottom(dens)).toDp() } >= 600.dp
                val mainViews = if (wide) listOfNotNull(View.FEED, View.FAVS, View.CAL, View.BACK, View.CHRON, View.MAP, View.ALBUMS, View.CHECK, View.STATS, if (vm.index?.snapData?.isNotEmpty() == true) View.SNAP else null, View.SOCIAL, View.SHOP, View.SETTINGS)
                else listOf(View.FEED, View.FAVS, View.CAL, View.BACK) // 1.4.0: unten höchstens 4 Tabs, alles andere in der Seitenleiste (☰)
                BackHandler(vm.selecting) { vm.clearSel() }
                LaunchedEffect(vm.view) { vm.clearSel() }
                BackHandler(vm.view != View.FEED && !vm.selecting) { vm.view = if (!wide && vm.view !in mainViews) View.MORE else View.FEED }
                // 1.4.0: Seitenleiste auch am Handy – alle Bereiche + Werkzeuge, geöffnet über ☰ in der Kopfzeile
                val drawer = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
                LaunchedEffect(vm.drawerOpen) { if (vm.drawerOpen) drawer.open() else drawer.close() }
                LaunchedEffect(drawer.currentValue) { if (drawer.currentValue == androidx.compose.material3.DrawerValue.Closed) vm.drawerOpen = false }
                // 1.4.3: Zurück geht den Weg zurück (Album → Alben, Ordner → Ordneransicht, Kalendertag → Kalender …),
                // statt die App zu beenden. Verlauf aus Ansicht + Album/Ordner/Quelle (Suche und Filterchips zählen nicht).
                val hist = remember { androidx.compose.runtime.mutableStateListOf<NavKey>() }
                val restoring = remember { booleanArrayOf(false) }
                LaunchedEffect(vm.view, vm.filter.ualbum, vm.filter.album, vm.filter.folder, vm.filter.src) {
                    val cur = NavKey(vm.view, vm.filter.ualbum, vm.filter.album, vm.filter.folder, vm.filter.src)
                    if (restoring[0]) restoring[0] = false
                    else if (hist.lastOrNull() != cur) { hist.removeAll { it == cur }; hist.add(cur); while (hist.size > 40) hist.removeAt(0) }
                }
                val filtered = vm.filter.ualbum != null || vm.filter.album != null || vm.filter.folder != null || vm.filter.src != null
                BackHandler(!vm.selecting && vm.view == View.FEED && filtered && hist.size <= 1) { vm.filterBy(vm.filter.copy(ualbum = null, album = null, folder = null, src = null)) }
                BackHandler(!vm.selecting && hist.size > 1) {
                    hist.removeAt(hist.lastIndex); val k = hist.last(); restoring[0] = true
                    vm.view = k.view; vm.filterBy(vm.filter.copy(ualbum = k.ualbum, album = k.album, folder = k.folder, src = k.src))
                }
                BackHandler(vm.drawerOpen) { vm.drawerOpen = false }
                androidx.compose.material3.ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = !wide, drawerContent = { if (!wide) NavDrawer(vm) }) {
                Row(Modifier.fillMaxSize()) {
                    if (wide) NavigationRail(containerColor = pal.panel, windowInsets = appInsets().only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)) {
                        // Wenig verfügbare Höhe (Querformat, abzüglich Leisten) → ohne Beschriftung, Leiste scrollt
                        val tall = tallScreen
                        if (tall) Logo(Modifier.padding(vertical = 10.dp))
                        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                            mainViews.forEach { v ->
                                NavigationRailItem(selected = vm.view == v, onClick = { vm.view = v }, icon = { Icon(viewIcon(v), null) }, label = if (tall) ({ Text(tr(v.title), fontSize = 11.sp, maxLines = 1) }) else null,
                                    colors = NavigationRailItemDefaults.colors(indicatorColor = pal.acc, selectedIconColor = pal.onAcc, selectedTextColor = pal.fg, unselectedIconColor = pal.muted, unselectedTextColor = pal.muted))
                            }
                            NavigationRailItem(selected = vm.privateOpen, onClick = { actions.openPrivate() }, icon = { Icon(Icons.Filled.Lock, null) }, label = if (tall) ({ Text(tr("Privat"), fontSize = 11.sp, maxLines = 1) }) else null,
                                modifier = Modifier.testTag("rail_private"),
                                colors = NavigationRailItemDefaults.colors(indicatorColor = pal.acc, selectedIconColor = pal.onAcc, selectedTextColor = pal.fg, unselectedIconColor = pal.muted, unselectedTextColor = pal.muted))
                        }
                    }
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = pal.bg,
                        contentWindowInsets = appInsets().only(if (wide) WindowInsetsSides.End + WindowInsetsSides.Bottom else WindowInsetsSides.Horizontal),
                        topBar = { TopBar(vm, wide) },
                        bottomBar = {
                            if (!wide) NavigationBar(containerColor = pal.panel, windowInsets = appInsets().only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)) {
                                mainViews.forEach { v ->
                                    val sel = vm.view == v || (v == View.MORE && vm.view !in mainViews)
                                    NavigationBarItem(selected = sel, onClick = { vm.view = v }, icon = { Icon(viewIcon(v), null) }, label = { Text(tr(v.title), fontSize = 11.sp, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = pal.acc, selectedIconColor = pal.onAcc, selectedTextColor = pal.fg, unselectedIconColor = pal.muted, unselectedTextColor = pal.muted))
                                }
                            }
                        },
                    ) { pad ->
                        Box(Modifier.padding(pad).fillMaxSize()) {
                            AnimatedContent(vm.view, transitionSpec = { (fadeIn(tween(if (Motion.reduced) 0 else 260)) + slideInVertically(tween(if (Motion.reduced) 0 else 260)) { it / 30 }) togetherWith fadeOut(tween(if (Motion.reduced) 0 else 120)) }, label = "view") { v ->
                                when (v) {
                                    View.FEED -> FeedScreen(vm, wide); View.FAVS -> dev.flondy.snapchronik.ui.screens.FavsScreen(vm, wide); View.CAL -> dev.flondy.snapchronik.ui.screens.CalScreen(vm); View.BACK -> BackScreen(vm); View.CHRON -> ChronScreen(vm); View.MAP -> MapScreen(vm)
                                    View.ALBUMS -> AlbumsScreen(vm); View.CHECK -> CheckScreen(vm); View.STATS -> StatsScreen(vm); View.SNAP -> SnapScreen(vm); View.SOCIAL -> dev.flondy.snapchronik.ui.screens.SocialScreen(vm)
                                    View.SHOP -> ShopScreen(vm, bs); View.SETTINGS -> SettingsScreen(vm); View.MORE -> MoreScreen(vm)
                                }
                            }
                        }
                    }
                }
                }
                if (pal.fx == "grain" && !Motion.reduced) Grain()
                vm.previewSkin?.let { id -> PreviewBar(vm, id) }
                vm.progress?.let { ScanDialog(vm) }
                vm.toolProgress?.let { (a, b) -> AlertDialog(onDismissRequest = {}, confirmButton = {}, text = { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { CircularProgressIndicator(color = pal.acc); Spacer(Modifier.height(12.dp)); Text("$a / $b") } }) }
                vm.premiumAsk?.let { PremiumAskDialog(vm, it) }
                if (vm.pcDialog) PcDialog(vm)
                if (vm.albumAsk) AlbumPickDialog(vm)
                if (vm.folderBrowser) FolderBrowserDialog(vm)
                if (vm.privateOpen) dev.flondy.snapchronik.ui.screens.PrivateScreen(vm)
                if (vm.moreAppsOpen) dev.flondy.snapchronik.ui.screens.MoreAppsScreen(vm)
                if (vm.guideOpen) dev.flondy.snapchronik.ui.screens.GuideScreen(vm)
                if (vm.storageOpen) dev.flondy.snapchronik.ui.screens.StorageScreen(vm)
                if (vm.trashOpen) dev.flondy.snapchronik.ui.screens.TrashScreen(vm)
                dev.flondy.snapchronik.ui.screens.TrashAskDialog(vm)
                dev.flondy.snapchronik.ui.screens.GalleryDeleteLauncher(vm)
                vm.viewer?.let { (l, i) -> androidx.compose.runtime.key(l) { Viewer(vm, l, i) } }
                dev.flondy.snapchronik.ui.screens.PrivateAskDialog(vm)
                vm.reels?.let { (l, s) -> androidx.compose.runtime.key(l) { dev.flondy.snapchronik.ui.screens.Reels(vm, l, s) } }
                vm.wrappedYear?.let { WrappedStory(vm, it) }
                if (vm.frameMode) dev.flondy.snapchronik.ui.screens.FrameMode(vm)
                if (vm.onboarding && vm.libraries.isEmpty() && vm.libId == null) Onboarding(vm)
                if (vm.feedbackAsk) dev.flondy.snapchronik.ui.screens.FeedbackDialog(vm)
                if (vm.aboutAsk) dev.flondy.snapchronik.ui.screens.AboutDialog(vm)
                if (vm.shareOpen) dev.flondy.snapchronik.ui.screens.ShareSheet(vm)
                if (vm.shotsOpen) dev.flondy.snapchronik.ui.screens.MyShotsScreen(vm)
                dev.flondy.snapchronik.ui.screens.ShotHint(vm)
                if (vm.questOpen) dev.flondy.snapchronik.ui.screens.QuestScreen(vm)
                dev.flondy.snapchronik.ui.screens.ShareHintCard(vm)
                dev.flondy.snapchronik.ui.screens.WelcomeDialog(vm)
                dev.flondy.snapchronik.ui.screens.TipBubble(vm)
                LaunchedEffect(vm.view) { vm.markUsed(vm.view.name.lowercase()) }
                if (vm.tipsAsk) dev.flondy.snapchronik.ui.screens.TipsDialog(vm, bs)
                if (vm.langAsk) dev.flondy.snapchronik.ui.screens.LanguagePicker(vm)
                Confetti(vm.confetti)
                Toast(vm)
            }
        }
    }
}

@Composable
fun Logo(modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Box(modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(p.acc), contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoLibrary, null, tint = p.onAcc, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun TopBar(vm: MainViewModel, wide: Boolean) {
    val p = LocalPal.current; val act = LocalActions.current
    var menu by remember { mutableStateOf(false) }
    // 1.3.0: Auswahlleiste statt Kopfzeile, solange etwas ausgewählt ist
    if (vm.selecting) { SelectionBar(vm, wide); return }
    Column(Modifier.background(p.panel).barsPadding(WindowInsetsSides.Top + if (wide) WindowInsetsSides.End else WindowInsetsSides.Horizontal)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!wide) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { vm.drawerOpen = true }.testTag("menu").semantics { contentDescription = tr("Menü") }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.Menu, null, tint = p.fg) }
            Box {
                val name = if (vm.libId == Demo.ID) "Demo" else vm.libraries.firstOrNull { it.id == vm.libId }?.name ?: tr("Bibliothek")
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(20.dp)).clickable { menu = true }.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = if (wide) 260.dp else 130.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Folder, null, Modifier.size(16.dp), tint = p.fg); Spacer(Modifier.width(6.dp))
                    Text(name, color = p.fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)); Icon(Icons.Filled.ArrowDropDown, null, tint = p.muted)
                }
                DropdownMenu(menu, { menu = false }, containerColor = p.panel) {
                    vm.libraries.forEach { l -> DropdownMenuItem(text = { Text(l.name + if (l.count >= 0) "  · ${l.count}" else "", color = if (l.id == vm.libId) p.acc else p.fg) }, leadingIcon = { Icon(if (l.kind == "gallery") Icons.Filled.PhotoLibrary else Icons.Filled.Folder, null, tint = p.muted) }, onClick = { menu = false; vm.open(l.id) }) }
                    HorizontalDivider(color = p.line)
                    val pro = if (!vm.canAddLibrary()) "  PRO" else ""
                    DropdownMenuItem(text = { Text(tr("Handy-Galerie") + pro, color = p.fg) }, leadingIcon = { Icon(Icons.Filled.Add, null, tint = p.muted) }, onClick = { menu = false; act.addGallery() })
                    DropdownMenuItem(text = { Text(tr("Ordner wählen") + pro, color = p.fg) }, leadingIcon = { Icon(Icons.Filled.Add, null, tint = p.muted) }, onClick = { menu = false; act.pickFolder() })
                    DropdownMenuItem(text = { Text(tr("Demo ansehen"), color = p.fg) }, leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, tint = p.muted) }, onClick = { menu = false; vm.openDemo() })
                }
            }
            if (vm.view == View.FEED) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, null, Modifier.size(18.dp), tint = p.muted); Spacer(Modifier.width(6.dp))
                    Box(Modifier.weight(1f)) {
                        if (vm.filter.q.isEmpty()) Text(tr("Suchen") + " … 2020, 31.01.2020", color = p.muted, fontSize = 13.sp, maxLines = 1)
                        BasicTextField(vm.filter.q, { vm.filterBy(vm.filter.copy(q = it)) }, singleLine = true, textStyle = TextStyle(color = p.fg, fontSize = 13.sp), cursorBrush = SolidColor(p.acc), modifier = Modifier.fillMaxWidth())
                    }
                }
            } else Spacer(Modifier.weight(1f))
            CaptureButtons(vm, wide)
            if (vm.ent.premium) Text("PREMIUM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.onAcc, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(p.acc).padding(horizontal = 7.dp, vertical = 2.dp))
        }
        if (vm.view == View.FEED) Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val f = vm.filter
            Chip("▶ " + tr("Snap-Feed"), false) { vm.openReels() }
            Box(Modifier.testTag("chip_private")) { Chip("🔒 " + tr("Privat"), false) { act.openPrivate() } }
            Chip(tr("Fotos"), f.photos) { vm.filterBy(f.copy(photos = !f.photos, videos = false)) }
            Chip(tr("Videos"), f.videos) { vm.filterBy(f.copy(videos = !f.videos, photos = false)) }
            // 1.4.6: Format filtern, Zeitleiste und kompakte Ansicht umschalten
            Box(Modifier.testTag("chip_portrait")) { Chip(tr("Hochformat"), f.orient == "h") { vm.filterBy(f.copy(orient = if (f.orient == "h") null else "h")) } }
            Box(Modifier.testTag("chip_landscape")) { Chip(tr("Querformat"), f.orient == "q") { vm.filterBy(f.copy(orient = if (f.orient == "q") null else "q")) } }
            Box(Modifier.testTag("chip_timeline")) { Chip("📅 " + tr("Zeitleiste"), vm.timeline) { vm.chooseTimeline(!vm.timeline) } }
            Box(Modifier.testTag("chip_compact")) { Chip(tr("Kompakt"), vm.compact) { vm.chooseCompact(!vm.compact) } }
            Chip(tr("mit Sticker"), f.sticker) { vm.filterBy(f.copy(sticker = !f.sticker)) }
            Chip(tr("mit Ort"), f.place) { vm.filterBy(f.copy(place = !f.place)) }
            Chip("♥ " + tr("Favoriten"), f.fav) { vm.filterBy(f.copy(fav = !f.fav)) }
            Chip(tr("Ordner"), f.folder != null) { vm.openFolderBrowser() }
            f.folder?.let { folder -> Chip("✕ ${tr("Ordner")}: $folder", true) { vm.filterBy(f.copy(folder = null)) } }
            f.album?.let { Chip("✕ $it", true) { vm.filterBy(f.copy(album = null)) } }
            f.ualbum?.let { a -> vm.albums.firstOrNull { it.id == a }?.let { Chip("✕ ▣ ${it.name}", true) { vm.filterBy(f.copy(ualbum = null)) } } }
            // 1.3.0: Quelle (nur wenn mehrere vorhanden) und Sortierung
            val srcs = remember(vm.index) { (vm.index?.items ?: emptyList()).mapTo(HashSet()) { it.src }.filter { it in setOf("snap", "insta", "fb") } }
            if (srcs.isNotEmpty()) for (sv in listOf("snap" to "Snapchat", "insta" to "Instagram", "fb" to "Facebook")) if (sv.first in srcs) Chip(sv.second, f.src == sv.first) { vm.filterBy(f.copy(src = if (f.src == sv.first) null else sv.first)) }
            Box {
                var sm by remember { mutableStateOf(false) }
                Chip("⇅ " + dev.flondy.snapchronik.ui.screens.sortLabel(vm.sort), vm.sort != "new") { sm = true }
                DropdownMenu(sm, { sm = false }, containerColor = p.panel) {
                    for (o in listOf("new", "old", "name", "size")) DropdownMenuItem(text = { Text((if (vm.sort == o) "✓ " else "    ") + dev.flondy.snapchronik.ui.screens.sortLabel(o), color = p.fg) }, onClick = { sm = false; vm.chooseSort(o) })
                }
            }
            if (f != dev.flondy.snapchronik.ui.Filter()) Chip("✕ " + tr("Filter zurücksetzen"), false) { vm.filterBy(dev.flondy.snapchronik.ui.Filter()) }
        }
        // 1.4.5: einmal zeigen, wo der private Bereich ist und wie er funktioniert
        if (vm.view == View.FEED && vm.privHint && vm.libraries.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.panel2).border(1.dp, p.acc, RoundedCornerShape(14.dp)).padding(12.dp).testTag("priv_hint"), verticalAlignment = Alignment.CenterVertically) {
            Text("🔒", fontSize = 22.sp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Privater Bereich"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(tr("Oben auf „🔒 Privat“ tippen. Hinein kommen Bilder, wenn du sie lange drückst und „Privat“ wählst. Sie verschwinden dann aus Fotos und allen Ansichten, bleiben aber unverändert in deiner Galerie."), color = p.muted, fontSize = 12.sp)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Öffnen"), color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(p.acc).clickable { vm.privHintDone(); act.openPrivate() }.padding(horizontal = 12.dp, vertical = 6.dp))
                    Text(tr("Verstanden"), color = p.fg, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { vm.privHintDone() }.testTag("priv_hint_ok").padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
    }
}

/** 1.3.0: Leiste für die Mehrfachauswahl. */
@Composable
private fun SelectionBar(vm: MainViewModel, wide: Boolean) {
    val p = LocalPal.current; val act = LocalActions.current
    Column(Modifier.background(p.panel2).barsPadding(WindowInsetsSides.Top + if (wide) WindowInsetsSides.End else WindowInsetsSides.Horizontal)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ vm.clearSel() }) { Icon(Icons.Filled.Close, tr("Auswahl beenden"), tint = p.fg) }
            Text(tr("{0} ausgewählt", vm.selected.size), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1)
            TextButton({ vm.selectAll() }) { Text(tr("Alle"), color = p.acc, fontWeight = FontWeight.SemiBold) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelAction(Icons.Filled.Favorite, tr("Favorit")) { vm.favSelected() }
            SelAction(Icons.Filled.Collections, tr("Zum Album")) { vm.albumAsk = true }
            if (vm.filter.ualbum != null) SelAction(Icons.Filled.Close, tr("Aus Album entfernen")) { vm.removeSelectedFromAlbum() }
            SelAction(Icons.Filled.Share, tr("Teilen")) { act.shareMany(vm.selectedItems()); vm.clearSel() }
            SelAction(Icons.Filled.Lock, tr("Privat")) { vm.privateAsk = vm.selectedItems().filter { it.demo < 0 && !it.uri.startsWith("http") }.ifEmpty { null } ?: run { vm.toast = tr("Nur eigene Dateien auf diesem Gerät"); null } }
            SelAction(Icons.Filled.Delete, tr("Löschen"), Modifier.testTag("sel_trash")) { vm.moveSelectedToTrash() }
            if (vm.selected.size == 1) SelAction(Icons.Filled.OpenInFull, tr("Öffnen")) { val l = vm.list; val i = l.indexOfFirst { it.id in vm.selected }; vm.clearSel(); if (i >= 0) vm.viewer = l to i }
        }
    }
}

@Composable
private fun SelAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(modifier.clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.acc, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(label, color = p.fg, fontSize = 13.sp, maxLines = 1)
    }
}

/** 1.3.0: Ausgewählte Bilder/Videos zu einem Album hinzufügen oder ein neues Album anlegen. */
@Composable
fun AlbumPickDialog(vm: MainViewModel) {
    val p = LocalPal.current
    var name by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = { vm.albumAsk = false }, containerColor = p.panel,
        title = { Text(tr("Zum Album hinzufügen") + " · ${vm.selected.size}", color = p.fg) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("Neues Album"), color = p.muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text(tr("Name, z. B. Urlaub 2024"), color = p.muted) }, modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.fg, unfocusedTextColor = p.fg, focusedBorderColor = p.acc, unfocusedBorderColor = p.line, cursorColor = p.acc))
                    Spacer(Modifier.width(8.dp))
                    Btn(tr("Anlegen"), primary = true, enabled = name.isNotBlank()) { vm.newAlbumFromSelection(name) }
                }
                if (vm.albums.isNotEmpty()) Text(tr("Vorhandene Alben"), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
                vm.albums.sortedByDescending { it.created }.forEach { a ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { vm.addSelectedTo(a.id) }.padding(vertical = 10.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Collections, null, tint = p.acc, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                        Text(a.name, color = p.fg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${a.items.size}", color = p.muted, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton({ vm.albumAsk = false }) { Text(tr("Abbrechen"), color = p.acc) } })
}

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) = Chip(text, on, Modifier, onClick)

@Composable
fun Chip(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Text(text, color = if (on) p.onAcc else p.fg, fontSize = 12.5.sp, maxLines = 1, modifier = modifier.clip(RoundedCornerShape(16.dp)).background(if (on) p.acc else p.panel2).border(1.dp, if (on) p.acc else p.line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp))
}

@Composable
fun Badge(text: String, ghost: Boolean = false) {
    val p = LocalPal.current
    Text(text, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (ghost) p.acc else p.onAcc, modifier = Modifier.clip(RoundedCornerShape(8.dp)).then(if (ghost) Modifier.border(1.dp, p.acc, RoundedCornerShape(8.dp)) else Modifier.background(p.acc)).padding(horizontal = 6.dp, vertical = 1.dp))
}

@Composable
private fun PreviewBar(vm: MainViewModel, id: String) {
    val p = LocalPal.current; val s = vm.skins.byId(id) ?: return
    Box(Modifier.fillMaxWidth().barsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).padding(top = 64.dp), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.clip(RoundedCornerShape(20.dp)).background(p.acc).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("👀 ${dev.flondy.snapchronik.i18n.loc(s.name, s.nameEn)} – ${tr("Vorschau")} ${vm.previewLeft}s", color = p.onAcc, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(tr("Premium freischalten"), color = p.onAcc, fontSize = 13.sp, modifier = Modifier.clickable { vm.view = View.SHOP })
            Text("✕", color = p.onAcc, modifier = Modifier.clickable { vm.stopPreview() })
        }
    }
}

@Composable
private fun ScanDialog(vm: MainViewModel) {
    val p = LocalPal.current; val pr = vm.progress ?: return
    AlertDialog(onDismissRequest = {}, containerColor = p.panel, title = { Text(tr("Wird eingelesen …"), color = p.fg) }, text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            if (pr.total > 0) Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { pr.done.toFloat() / pr.total }, modifier = Modifier.size(120.dp), color = p.acc, trackColor = p.line, strokeWidth = 9.dp)
                Text("${(pr.done * 100 / pr.total)}%", color = p.fg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            } else CircularProgressIndicator(modifier = Modifier.size(120.dp), color = p.acc, trackColor = p.line, strokeWidth = 9.dp)
            Spacer(Modifier.height(14.dp))
            Text(if (pr.phase == "walk") tr("Ordner werden durchsucht") + " · ${pr.done}" else tr("Datum wird gelesen") + " · ${pr.done} / ${pr.total}", color = p.muted, fontSize = 13.sp)
            Text(pr.current, color = p.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }, confirmButton = { TextButton({ vm.stopScan() }) { Text(tr("Abbrechen"), color = p.acc) } })
}

@Composable
private fun Toast(vm: MainViewModel) {
    val p = LocalPal.current; val msg = vm.toast
    LaunchedEffect(msg) { if (msg != null) { kotlinx.coroutines.delay(2800); vm.toast = null } }
    Box(Modifier.fillMaxSize().barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal).padding(bottom = 84.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(msg != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
            Surface(shape = RoundedCornerShape(12.dp), color = p.panel, tonalElevation = 6.dp, shadowElevation = 8.dp, modifier = Modifier.border(1.dp, p.line, RoundedCornerShape(12.dp))) {
                Text(msg ?: "", color = p.fg, modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp), fontSize = 13.5.sp)
            }
        }
    }
}

@Composable
private fun Grain() {
    val seed = remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(120); seed.value++ } }
    Canvas(Modifier.fillMaxSize()) {
        val r = Random(seed.value)
        repeat(900) { drawCircle(if (r.nextBoolean()) Color.White.copy(alpha = .06f) else Color.Black.copy(alpha = .08f), 1.2f, androidx.compose.ui.geometry.Offset(r.nextFloat() * size.width, r.nextFloat() * size.height)) }
    }
}

@Composable
private fun Confetti(trigger: Int) {
    if (trigger == 0 || Motion.reduced) return
    val p = LocalPal.current
    val anim = remember(trigger) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(trigger) { anim.snapTo(0f); anim.animateTo(1f, tween(2200)) }
    if (anim.value >= 1f) return
    val parts = remember(trigger) { List(140) { Triple(Random.nextFloat() * 2 - 1, -Random.nextFloat() * 1.4f - 0.4f, listOf(p.acc, p.acc2, Color(0xFFFF4D6D), Color.White, Color(0xFF7CFFB2)).random()) } }
    Canvas(Modifier.fillMaxSize()) {
        val t = anim.value * 2.2f
        parts.forEach { (vx, vy, c) ->
            val x = size.width / 2 + vx * size.width * 0.45f * t; val y = size.height / 3 + (vy * t + 0.9f * t * t) * size.height * 0.35f
            drawRect(c, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(12f, 6f))
        }
    }
}


/** 1.2.0: „Vom PC laden“ – Link aus „Aufs Handy“ in Snap Chronik für Windows eingeben. */
@Composable
fun PcDialog(vm: MainViewModel) {
    val p = LocalPal.current
    var link by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    androidx.compose.material3.AlertDialog(onDismissRequest = { vm.pcDialog = false }, containerColor = p.panel,
        title = { Text("💻 " + tr("Vom PC laden"), color = p.fg) },
        text = { Column {
            Text(tr("Am PC in Snap Chronik „Aufs Handy“ starten und den angezeigten Link hier eingeben. Handy und PC müssen im selben WLAN sein. Die Fotos bleiben auf dem PC – nichts wird kopiert."), color = p.muted, fontSize = 13.sp)
            androidx.compose.material3.OutlinedTextField(link, { link = it }, Modifier.fillMaxWidth().padding(top = 10.dp), placeholder = { Text("http://192.168.…:8765/?k=…") }, singleLine = true)
            if (vm.pcBusy) Text("…", color = p.muted)
        } },
        confirmButton = { androidx.compose.material3.TextButton({ vm.addPc(link); vm.pcDialog = false }, enabled = link.isNotBlank() && !vm.pcBusy) { Text(tr("Verbinden"), color = p.acc) } },
        dismissButton = { androidx.compose.material3.TextButton({ vm.pcDialog = false }) { Text(tr("Abbrechen"), color = p.muted) } })
}


/** 1.4.0: Seitenleiste fürs Handy – wie die Navigationsleiste am Tablet, dazu die Werkzeuge. */
@Composable
private fun NavDrawer(vm: MainViewModel) {
    LocalActionsHolder.act = LocalActions.current
    val p = LocalPal.current; val items = vm.index?.items ?: emptyList()
    val views = listOfNotNull(View.FEED, View.FAVS, View.CAL, View.BACK, View.CHRON, View.MAP, View.ALBUMS, View.CHECK, View.STATS, if (vm.index?.snapData?.isNotEmpty() == true) View.SNAP else null, View.SOCIAL, View.SHOP, View.SETTINGS)
    val go: (() -> Unit) -> Unit = { f -> vm.drawerOpen = false; f() }
    androidx.compose.material3.ModalDrawerSheet(drawerContainerColor = p.panel, windowInsets = appInsets().only(WindowInsetsSides.Vertical + WindowInsetsSides.Start), modifier = Modifier.widthIn(max = 320.dp).testTag("drawer")) {
        Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.padding(start = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(); Spacer(Modifier.width(10.dp))
                Column { Text("Snap Chronik", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(tr("{0} Erinnerungen", items.size), color = p.muted, fontSize = 12.sp) }
            }
            dev.flondy.snapchronik.ui.screens.MoreAppsBanner(vm, Modifier.padding(bottom = 10.dp)) { go { vm.moreAppsOpen = true } }
            views.forEach { v ->
                androidx.compose.material3.NavigationDrawerItem(label = { Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(v.title), modifier = Modifier.weight(1f, fill = false), maxLines = 1)
                        if ((v == View.STATS || v == View.SOCIAL) && !vm.ent.premium) { Spacer(Modifier.width(8.dp)); Badge("PRO", ghost = true) }
                    } },
                    icon = { Icon(viewIcon(v), null) }, selected = vm.view == v, onClick = { go { vm.view = v } }, modifier = Modifier.height(48.dp),
                    colors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(selectedContainerColor = p.acc, selectedIconColor = p.onAcc, selectedTextColor = p.onAcc, unselectedContainerColor = Color.Transparent, unselectedIconColor = p.muted, unselectedTextColor = p.fg))
            }
            // 1.4.5: Privat wie ein normaler Bereich
            androidx.compose.material3.NavigationDrawerItem(label = { Text(tr("Privat"), maxLines = 1) }, icon = { Icon(Icons.Filled.Lock, null) }, selected = vm.privateOpen,
                onClick = { go { LocalActionsHolder.act?.openPrivate() } }, modifier = Modifier.height(48.dp).testTag("drawer_private"),
                colors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(selectedContainerColor = p.acc, selectedIconColor = p.onAcc, selectedTextColor = p.onAcc, unselectedContainerColor = Color.Transparent, unselectedIconColor = p.muted, unselectedTextColor = p.fg))
            // 1.5.0: Teilen & Belohnungen (Teilen-Quest)
            androidx.compose.material3.NavigationDrawerItem(label = { Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Teilen & Belohnungen"), maxLines = 1, modifier = Modifier.weight(1f, fill = false)); Spacer(Modifier.width(8.dp))
                    Text(dev.flondy.snapchronik.core.Quest.RANKS[dev.flondy.snapchronik.core.Quest.rankIndex(vm.quest.xp)].second, fontSize = 14.sp) } },
                icon = { Icon(Icons.Filled.EmojiEvents, null) }, selected = vm.questOpen,
                onClick = { go { vm.questOpen = true } }, modifier = Modifier.height(48.dp).testTag("drawer_quest"),
                colors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(selectedContainerColor = p.acc, selectedIconColor = p.onAcc, selectedTextColor = p.onAcc, unselectedContainerColor = Color.Transparent, unselectedIconColor = p.muted, unselectedTextColor = p.fg))
            HorizontalDivider(color = p.line, modifier = Modifier.padding(vertical = 8.dp))
            Text(tr("Werkzeuge"), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
            @Composable fun tool(icon: ImageVector, label: String, f: () -> Unit) = androidx.compose.material3.NavigationDrawerItem(label = { Text(label, maxLines = 1) }, icon = { Icon(icon, null) }, selected = false, onClick = { go(f) }, modifier = Modifier.height(46.dp),
                colors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent, unselectedIconColor = p.muted, unselectedTextColor = p.fg))
            tool(Icons.Filled.PlayArrow, tr("Snap-Feed")) { vm.openReels() }
            tool(Icons.Filled.Slideshow, tr("Diashow starten")) { if (vm.list.isNotEmpty()) { vm.slideshow = true; vm.viewer = vm.list to 0 } }
            tool(Icons.Filled.Shuffle, tr("Zufällige Erinnerung")) { if (items.isNotEmpty()) vm.viewer = items to items.indices.random() }
            tool(Icons.Filled.Wallpaper, tr("Bilderrahmen") + if (!vm.ent.premium) "  · PRO" else "") { vm.startFrame() }
            tool(Icons.Filled.Language, tr("Sprache & Land")) { vm.langAsk = true }
            tool(Icons.Filled.PhotoCamera, tr("Screenshot")) { LocalActionsHolder.act?.screenshot() }
            tool(Icons.Filled.PhotoLibrary, tr("Meine Screenshots & Aufnahmen") + if (vm.newShots > 0) "  · ${vm.newShots}" else "") { vm.shotsOpen = true }
            tool(Icons.Filled.Lock, tr("Privater Bereich")) { LocalActionsHolder.act?.openPrivate() }
            tool(Icons.Filled.Storage, tr("Speicherplatz")) { vm.storageOpen = true }
            tool(Icons.Filled.Delete, tr("Papierkorb") + if (vm.trashCount > 0) "  · ${vm.trashCount}" else "") { vm.openTrash() }
            HorizontalDivider(color = p.line, modifier = Modifier.padding(vertical = 8.dp))
            tool(Icons.Filled.Lightbulb, tr("Was kann Snap Chronik?")) { vm.guideOpen = true }
            tool(Icons.Filled.Email, tr("Feedback & Ideen")) { vm.feedbackAsk = true }
            tool(Icons.Filled.Star, tr("App bewerten")) { LocalActionsHolder.act?.rateApp() }
            tool(Icons.Filled.Share, tr("App teilen")) { vm.openShare() }
            tool(Icons.Filled.Coffee, tr("Entwickler unterstützen")) { vm.tipsAsk = true }
            tool(Icons.Filled.Info, tr("Über Snap Chronik")) { vm.aboutAsk = true }
        }
    }
}

/**
 * 1.4.2 (§8/§9): Kopfleiste. Tablet/breit: 📷 · 🔗 · 📁 (mit Zähler neuer Dateien) direkt sichtbar.
 * Handy: nur ⋯ (die Suche steht schon in der Kopfzeile), dort Screenshot, Teilen, Meine Screenshots – und in der Seitenleiste unter „Werkzeuge“.
 */
@Composable
private fun CaptureButtons(vm: MainViewModel, wide: Boolean) {
    val p = LocalPal.current; val act = LocalActions.current
    @Composable fun ib(icon: ImageVector, label: String, tag: String, badge: Int = 0, f: () -> Unit) = Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = f).testTag(tag).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = p.fg)
        if (badge > 0) Text(if (badge > 99) "99+" else "$badge", color = p.onAcc, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp).clip(RoundedCornerShape(8.dp)).background(p.acc).padding(horizontal = 4.dp))
    }
    if (wide) {
        ib(Icons.Filled.PhotoCamera, tr("Screenshot"), "tb_shot") { act.screenshot() }
        ib(Icons.Filled.Share, tr("App teilen"), "tb_share") { vm.openShare() }
        ib(Icons.Filled.PhotoLibrary, tr("Meine Screenshots & Aufnahmen"), "tb_dir", vm.newShots) { vm.shotsOpen = true }
        ib(Icons.Filled.Lock, tr("Privater Bereich"), "tb_private") { act.openPrivate() }
    } else Box {
        var m by remember { mutableStateOf(false) }
        ib(Icons.Filled.MoreVert, tr("Mehr"), "tb_more", vm.newShots) { m = true }
        DropdownMenu(m, { m = false }, containerColor = p.panel) {
            DropdownMenuItem(text = { Text(tr("Screenshot"), color = p.fg) }, leadingIcon = { Icon(Icons.Filled.PhotoCamera, null, tint = p.muted) }, onClick = { m = false; act.screenshot() }, modifier = Modifier.testTag("more_shot"))
            DropdownMenuItem(text = { Text(tr("App teilen"), color = p.fg) }, leadingIcon = { Icon(Icons.Filled.Share, null, tint = p.muted) }, onClick = { m = false; vm.openShare() }, modifier = Modifier.testTag("more_share"))
            DropdownMenuItem(text = { Text(tr("Meine Screenshots & Aufnahmen") + if (vm.newShots > 0) " (${vm.newShots})" else "", color = p.fg) }, leadingIcon = { Icon(Icons.Filled.PhotoLibrary, null, tint = p.muted) }, onClick = { m = false; vm.shotsOpen = true }, modifier = Modifier.testTag("more_dir"))
            DropdownMenuItem(text = { Text(tr("Privater Bereich"), color = p.fg) }, leadingIcon = { Icon(Icons.Filled.Lock, null, tint = p.muted) }, onClick = { m = false; act.openPrivate() }, modifier = Modifier.testTag("more_private"))
        }
    }
}

/** Zugriff auf die Aktionen aus Lambdas außerhalb von @Composable (Seitenleiste). */
private object LocalActionsHolder { var act: Actions? = null }
