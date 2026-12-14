package org.eocalert.app

/** Where an address opens. */
enum class LinkDestination {
    /** In the app's web view. */
    APP,

    /** In a browser tab over the app; closing it returns to the same page. */
    BROWSER_TAB,

    /** In another app, such as the phone or the maps. */
    OTHER_APP,

    /** Nowhere: the link is ignored. */
    BLOCKED
    ;

    companion object {
        /**
         * @param isOwn the address belongs to the site
         * @param fromSite the page on screen belongs to the site
         * @param isTapped the person tapped something, and it isn't a redirect
         */
        fun of(scheme: String?, isOwn: Boolean, fromSite: Boolean, isTapped: Boolean) =
            when (scheme?.lowercase()) {
                // Redirects stay in the app, so signing in through another site
                // (such as Microsoft) can come back.
                "http", "https" -> if (!isOwn && fromSite && isTapped) BROWSER_TAB else APP

                // The web view's own addresses, such as about:blank.
                null, "about", "blob", "data", "javascript" -> APP

                // Files on the phone, and commands to other apps. The site has no use
                // for them, and Android ends the app if it passes a file: address on.
                "file", "content", "intent" -> BLOCKED

                // Such as tel:, sms:, mailto:, and geo:.
                else -> OTHER_APP
            }
    }
}
