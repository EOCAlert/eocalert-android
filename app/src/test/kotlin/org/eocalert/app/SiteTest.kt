package org.eocalert.app

import org.eocalert.app.Site.Companion.NO_PORT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteTest {
    private val site = Site("https", "alerts.yourmunicipality.example")

    @Test
    fun `opens the site's home page`() {
        assertEquals("https://alerts.yourmunicipality.example/", site.home)
        assertEquals("http://10.0.2.2:8000/", Site("http", "10.0.2.2", 8000).home)
    }

    @Test
    fun `this build uses https`() {
        assertTrue(Site.configured.home.startsWith("https://"))
    }

    @Test
    fun `knows its own pages`() {
        assertTrue(site.contains("https", "alerts.yourmunicipality.example", NO_PORT))
        assertTrue(site.contains("HTTPS", "ALERTS.yourmunicipality.example", NO_PORT))
    }

    @Test
    fun `every other address is another site`() {
        assertFalse(site.contains("http", "alerts.yourmunicipality.example", NO_PORT))
        assertFalse(site.contains("https", "yourmunicipality.example", NO_PORT))
        assertFalse(site.contains("https", "other.alerts.yourmunicipality.example", NO_PORT))
        assertFalse(site.contains("https", "alerts.yourmunicipality.example.evil.example", NO_PORT))
        assertFalse(site.contains("https", "alerts.yourmunicipality.example", 8443))
        assertFalse(site.contains(null, null, NO_PORT))
    }
}
