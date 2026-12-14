package org.eocalert.app

/** Which screen to show, and what to open next. No Android code, so it's easy to test. */
class ScreenState(private val home: String) {
    enum class Screen { SPLASH, PAGE, OFFLINE }

    var screen = Screen.SPLASH
        private set

    /** What "Try again" opens. */
    var retryAddress = home
        private set

    private var lastPage = home
    private var leftAt: Long? = null

    fun pageShown(address: String) {
        screen = Screen.PAGE
        lastPage = address
    }

    /**
     * A page couldn't be opened. Returns true if the person must be warned: they had
     * just sent a form, and it may or may not have gone through.
     */
    fun pageFailed(address: String, isForm: Boolean): Boolean {
        val mustWarn = isForm && screen == Screen.PAGE
        // Never send a form again by itself, which could send an alert twice: go
        // back to the page it was on.
        retryAddress = if (isForm) lastPage else address
        screen = Screen.OFFLINE
        return mustWarn
    }

    /** @param now milliseconds, from a clock that only moves forward */
    fun appLeft(now: Long) {
        leftAt = now
    }

    /** Returns true if the app was away so long that it must start again from [home]. */
    fun appReturned(now: Long): Boolean {
        val isLong = leftAt?.let { now - it >= LONG_ABSENCE } ?: false
        leftAt = null
        if (isLong) screen = Screen.SPLASH
        return isLong
    }

    companion object {
        /**
         * After this long away (two hours), start again from the home screen instead
         * of showing an old page. The site alone decides who is signed out.
         */
        const val LONG_ABSENCE = 2 * 60 * 60 * 1_000L
    }
}
