package org.eocalert.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import kotlin.concurrent.thread
import org.eocalert.app.ScreenState.Screen

/**
 * The web view and what the app does around it: links to other sites, and failed
 * pages.
 *
 * Pages are only ever loaded by address, never with WebView's reload(): that repeats
 * a form that was just submitted, which could send an alert twice.
 */
class Browser(
    private val activity: Activity,
    private val webView: WebView,
    private var site: Site,
    private val listener: Listener
) {
    interface Listener {
        fun onScreenChanged(screen: Screen)

        /** The person just sent a form, and it may or may not have gone through. */
        fun onFormMayHaveFailed()

        /** Going back a page has become possible, or impossible. */
        fun onCanGoBackChanged(canGoBack: Boolean)
    }

    private val state = ScreenState(site.home)
    private val handler = Handler(Looper.getMainLooper())
    private var isLoading = false

    /**
     * The page being opened has failed, so ignore what Android still reports about it.
     * Cleared when something else is opened, not in onPageStarted: that can come after
     * the failure.
     */
    private var hasFailed = false

    init {
        @SuppressLint("SetJavaScriptEnabled") // the site is EOCAlert's own
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        // Tells the site it's shown in the app, and which version. Information only:
        // anyone can send the same text, so the site must never trust it.
        webView.settings.userAgentString += " EOCAlert/${BuildConfig.VERSION_NAME} (Android)"
        webView.webViewClient = Client()
        // With this, Android shows the page's own pop-ups. Without it, every "Are you
        // sure?" is answered with no, so an alert could silently not be sent.
        webView.webChromeClient = WebChromeClient()
        // Lets Chrome inspect the pages (chrome://inspect).
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        load(site.home)
    }

    fun goBack() {
        hasFailed = false
        webView.goBack()
    }

    /** From the offline screen: its button, and its own regular attempts. */
    fun tryAgain() {
        if (state.screen != Screen.OFFLINE || isLoading) return
        if (Site.canBeLocal && site == Site.configured) {
            findSiteAndLoad()
        } else {
            load(state.retryAddress)
        }
    }

    /** On the emulator, the local site may have started after the app. */
    private fun findSiteAndLoad() {
        isLoading = true
        thread {
            val current = Site.current()
            handler.post {
                if (activity.isDestroyed || state.screen != Screen.OFFLINE) return@post
                val address = if (current == site) state.retryAddress else current.home
                site = current
                load(address)
            }
        }
    }

    fun appLeft(now: Long) {
        state.appLeft(now)
        handler.removeCallbacks(regularAttempt)
        CookieManager.getInstance().flush() // keep the sign-in if Android ends the app
    }

    fun appReturned(now: Long) {
        if (state.appReturned(now)) {
            listener.onScreenChanged(state.screen)
            load(site.home)
        } else if (state.screen == Screen.OFFLINE) {
            handler.post(regularAttempt)
        }
    }

    fun close() = handler.removeCallbacksAndMessages(null)

    private fun load(address: String) {
        isLoading = true
        hasFailed = false
        webView.loadUrl(address)
        // Whatever goes wrong, never wait forever.
        waitAtMost(20_000) {
            hasFailed = true
            webView.stopLoading()
            couldNotOpen(address, isForm = false)
        }
    }

    private val regularAttempt =
        object : Runnable {
            override fun run() {
                tryAgain()
                handler.postDelayed(this, 5_000)
            }
        }

    private var timeout: Runnable? = null

    /** Runs [action] later, unless something newer happens first. */
    private fun waitAtMost(milliseconds: Long, action: () -> Unit) {
        stopWaiting()
        timeout = Runnable(action).also { handler.postDelayed(it, milliseconds) }
    }

    private fun stopWaiting() {
        timeout?.let(handler::removeCallbacks)
        timeout = null
    }

    private fun showPage(address: String) {
        stopWaiting()
        handler.removeCallbacks(regularAttempt)
        isLoading = false
        state.pageShown(address)
        listener.onScreenChanged(state.screen)
    }

    private fun couldNotOpen(address: String, isForm: Boolean) {
        stopWaiting()
        isLoading = false
        val mustWarn = state.pageFailed(address, isForm)
        listener.onScreenChanged(state.screen)
        if (mustWarn) listener.onFormMayHaveFailed()
        handler.removeCallbacks(regularAttempt)
        handler.postDelayed(regularAttempt, 5_000)
    }

    private fun openInBrowserTab(address: Uri) {
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(activity, address)
        } catch (_: ActivityNotFoundException) {
            // This phone has no browser: stay on the page.
        }
    }

    private fun openInOtherApp(address: Uri) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, address))
        } catch (_: ActivityNotFoundException) {
            // No app for it: stay on the page.
        } catch (_: SecurityException) {
            // The app for it doesn't accept this from others: stay on the page.
        }
    }

    private inner class Client : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            val destination =
                LinkDestination.of(
                    scheme = request.url.scheme,
                    isOwn = site.contains(request.url),
                    fromSite = view.url?.let { site.contains(it.toUri()) } ?: false,
                    isTapped = request.hasGesture() && !request.isRedirect
                )
            when (destination) {
                LinkDestination.APP -> return false
                LinkDestination.BROWSER_TAB -> openInBrowserTab(request.url)
                LinkDestination.OTHER_APP -> openInOtherApp(request.url)
                LinkDestination.BLOCKED -> Unit
            }
            return true
        }

        override fun onPageCommitVisible(view: WebView, url: String) {
            // The page has started to arrive. If part of it hangs, show what there is
            // instead of waiting for onPageFinished.
            if (!hasFailed) waitAtMost(5_000) { showPage(url) }
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (!hasFailed) showPage(url)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) pageFailed(request)
        }

        override fun onReceivedHttpError(
            view: WebView,
            request: WebResourceRequest,
            errorResponse: WebResourceResponse
        ) {
            // The hosting answered, but EOCAlert itself is down or restarting.
            if (request.isForMainFrame && errorResponse.statusCode in 502..504) pageFailed(request)
        }

        private fun pageFailed(request: WebResourceRequest) {
            hasFailed = true
            couldNotOpen(request.url.toString(), isForm = request.method != "GET")
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
            // On the home screen, Back leaves the app instead of returning to sign-in.
            listener.onCanGoBackChanged(view.canGoBack() && url != site.home)
        }

        /** Android can end the page's process to free memory, or it can crash. */
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            // This web view can't be used again: start over with a new one.
            activity.recreate()
            return true
        }
    }
}
