package org.eocalert.app

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import kotlin.concurrent.thread
import org.eocalert.app.ScreenState.Screen
import org.eocalert.app.databinding.ActivityMainBinding

/** The app's only screen: the site, with the splash or the offline screen over it. */
class MainActivity :
    ComponentActivity(),
    Browser.Listener {
    private lateinit var views: ActivityMainBinding
    private lateinit var back: OnBackPressedCallback

    /** Null until the app knows which site to open. */
    private var browser: Browser? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        views = ActivityMainBinding.inflate(layoutInflater)
        setContentView(views.root)
        applyConfiguration()

        ViewCompat.setOnApplyWindowInsetsListener(views.root) { _, insets ->
            val covered =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
                )
            for (view in listOf(views.safeArea, views.offline)) {
                view.updatePadding(covered.left, covered.top, covered.right, covered.bottom)
            }
            WindowInsetsCompat.CONSUMED
        }

        views.offlineTitle.text = getString(R.string.cant_reach, getString(R.string.app_name))
        views.tryAgain.setOnClickListener { browser?.tryAgain() }
        back = onBackPressedDispatcher.addCallback(this, enabled = false) { browser?.goBack() }
        showSplash()

        thread {
            val site = Site.current()
            runOnUiThread { if (!isDestroyed) browser = Browser(this, views.webView, site, this) }
        }
    }

    override fun onStart() {
        super.onStart()
        browser?.appReturned(SystemClock.elapsedRealtime())
    }

    override fun onStop() {
        browser?.appLeft(SystemClock.elapsedRealtime())
        super.onStop()
    }

    override fun onDestroy() {
        browser?.close()
        views.safeArea.removeView(views.webView)
        views.webView.destroy()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        theme.rebase() // day or night colors
        super.onConfigurationChanged(newConfig)
        applyConfiguration()
    }

    override fun onScreenChanged(screen: Screen) {
        views.offline.isVisible = screen == Screen.OFFLINE
        when (screen) {
            Screen.SPLASH -> showSplash()
            Screen.PAGE, Screen.OFFLINE -> hideSplash()
        }
    }

    override fun onFormMayHaveFailed() {
        AlertDialog
            .Builder(this)
            .setTitle(getString(R.string.cant_reach, getString(R.string.app_name)))
            .setMessage(R.string.may_have_failed)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    override fun onCanGoBackChanged(canGoBack: Boolean) {
        back.isEnabled = canGoBack
    }

    private fun showSplash() {
        views.splash.animate().cancel()
        views.splash.alpha = 1f
        views.splash.isVisible = true
        views.splashName
            .animate()
            .alpha(1f)
            .setDuration(200)
        // On a slow connection, show that the app is still working.
        views.splashProgress
            .animate()
            .alpha(1f)
            .setStartDelay(2_000)
    }

    private fun hideSplash() {
        if (!views.splash.isVisible) return
        views.splash
            .animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                views.splash.visibility = View.GONE
                views.splashProgress.animate().cancel()
                views.splashProgress.alpha = 0f
            }
    }

    /**
     * Everything that depends on night mode or the screen's size. Android leaves it to
     * the app, because restarting the screen would lose what's typed in the page.
     */
    @SuppressLint("SourceLockedOrientationActivity")
    private fun applyConfiguration() {
        // Phones stay upright; tablets turn freely.
        val isTablet = resources.configuration.smallestScreenWidthDp >= 600
        requestedOrientation =
            if (isTablet) {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }

        enableEdgeToEdge()
        val background = getColor(R.color.launch_background)
        window.setBackgroundDrawableResource(R.color.launch_background)
        for (view in listOf(views.webView, views.offline, views.splash)) {
            view.setBackgroundColor(background)
        }
        for (view in listOf(views.offlineTitle, views.splashName)) view.setTextColor(getColor(R.color.text))
        views.offlineMessage.setTextColor(getColor(R.color.text_secondary))
    }
}
