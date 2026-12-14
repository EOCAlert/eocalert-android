package org.eocalert.app

import org.eocalert.app.LinkDestination.APP
import org.eocalert.app.LinkDestination.BLOCKED
import org.eocalert.app.LinkDestination.BROWSER_TAB
import org.eocalert.app.LinkDestination.OTHER_APP
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkDestinationTest {
    private fun destination(
        scheme: String? = "https",
        isOwn: Boolean = false,
        fromSite: Boolean = true,
        isTapped: Boolean = true
    ) = LinkDestination.of(scheme, isOwn, fromSite, isTapped)

    @Test
    fun `the site's own links stay in the app`() {
        assertEquals(APP, destination(isOwn = true))
    }

    @Test
    fun `links to other sites open in a browser tab`() {
        assertEquals(BROWSER_TAB, destination())
    }

    @Test
    fun `signing in through another site stays in the app`() {
        assertEquals(APP, destination(isTapped = false))
        assertEquals(APP, destination(fromSite = false))
    }

    @Test
    fun `phone numbers, email, and maps open their own apps`() {
        for (scheme in listOf("tel", "sms", "mailto", "geo", "TEL")) {
            assertEquals(scheme, OTHER_APP, destination(scheme))
        }
    }

    @Test
    fun `files and commands to other apps are ignored`() {
        for (scheme in listOf("file", "content", "intent")) assertEquals(BLOCKED, destination(scheme))
    }

    @Test
    fun `the web view keeps its own addresses`() {
        for (scheme in listOf(null, "about", "blob", "data")) assertEquals(APP, destination(scheme))
    }
}
