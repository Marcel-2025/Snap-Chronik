package dev.flondy.snapchronik

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.2.3: In der Großansicht mit einem Finger nach links/rechts wischen = nächstes/voriges Bild. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class SwipeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun wischenWechseltBild() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo() }
        val list = rule.runOnIdle { vm.list.filter { !it.video } }
        val n = list.size
        rule.runOnIdle { vm.viewer = list to 0 }
        rule.waitForIdle()
        rule.onNodeWithText("· 1 / $n", substring = true).assertExists()
        rule.onRoot().performTouchInput { swipeLeft() }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithText("· 2 / $n", substring = true).assertExists()
        rule.onRoot().performTouchInput { swipeLeft() }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithText("· 3 / $n", substring = true).assertExists()
        rule.onRoot().performTouchInput { swipeRight() }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        rule.onNodeWithText("· 2 / $n", substring = true).assertExists()
    }
}
