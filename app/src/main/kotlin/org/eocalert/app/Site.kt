package org.eocalert.app

import android.net.Uri
import android.os.Build
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** The EOCAlert site this app shows, and which addresses belong to it. */
data class Site(val scheme: String, val host: String, val port: Int = NO_PORT) {
    val home = "$scheme://$host${if (port == NO_PORT) "" else ":$port"}/"

    /** True for pages of this site, and false for every other site, even a subdomain. */
    fun contains(scheme: String?, host: String?, port: Int) = this.scheme.equals(scheme, ignoreCase = true) &&
        this.host.equals(host, ignoreCase = true) &&
        this.port == port

    fun contains(address: Uri) = contains(address.scheme, address.host, address.port)

    companion object {
        /** How [Uri] says that an address has no port. */
        const val NO_PORT = -1

        /** The site set in config/ or local-android/ when the app was built. */
        val configured = Site("https", BuildConfig.EOCALERT_HOST)

        /**
         * EOCAlert running on this computer (scripts/run.sh in the eocalert
         * repository). The emulator sees the computer it runs on as 10.0.2.2.
         */
        private val local = Site("http", "10.0.2.2", 8000)

        /**
         * In a debug build on the emulator: the local site if it's running, otherwise
         * the configured one. Everywhere else: the configured one.
         *
         * Waits for the network, so call it off the main thread.
         */
        fun current() = if (canBeLocal && local.answers()) local else configured

        /** True only in a debug build on the emulator. */
        val canBeLocal
            get() = BuildConfig.DEBUG && (Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish")

        private fun Site.answers(): Boolean = try {
            val connection = URL("${home}static/app_icon.svg").openConnection() as HttpURLConnection
            connection.requestMethod = "HEAD"
            connection.connectTimeout = 1_500
            connection.readTimeout = 5_000
            connection.responseCode // waits for an answer; any answer will do
            connection.disconnect()
            true
        } catch (_: IOException) {
            false
        }
    }
}
