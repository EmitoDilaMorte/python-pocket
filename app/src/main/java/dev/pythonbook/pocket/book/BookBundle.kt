package dev.pythonbook.pocket.book

import android.content.Context

object BookBundle {
    /**
     * `true` when `pocket/scripts/build-book.*` has copied the generated site
     * into the APK's assets.
     */
    fun isAvailable(context: Context): Boolean = runCatching {
        context.assets.open("book/index.html").close()
    }.isSuccess
}
