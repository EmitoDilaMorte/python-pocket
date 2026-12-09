package dev.pythonbook.pocket.book

/** Canonical URLs for the bundled book served by [androidx.webkit.WebViewAssetLoader]. */
object BookUris {
    const val ORIGIN = "https://appassets.androidplatform.net"
    const val BOOK_PREFIX = "$ORIGIN/assets/book/"

    const val INDEX = "index.html"

    fun absolute(path: String): String {
        val clean = path.trimStart('/').ifBlank { INDEX }
        return BOOK_PREFIX + clean
    }

    /** Converts an in-app URL into the key used to store reading progress. */
    fun relative(url: String): String {
        val withoutFragment = url.substringBefore('#')
        return if (withoutFragment.startsWith(BOOK_PREFIX)) {
            withoutFragment.removePrefix(BOOK_PREFIX)
        } else {
            withoutFragment
        }
    }
}
