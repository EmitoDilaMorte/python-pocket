# Methods annotated with @JavascriptInterface are kept by the default rules,
# but pin the bridge class so a future refactor cannot silently break it.
-keepclassmembers class dev.pythonbook.pocket.book.SnippetBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class dev.pythonbook.pocket.book.SnippetBridge { *; }

# Keep annotations used by Kotlin reflection-free code paths.
-dontwarn org.jetbrains.annotations.**
