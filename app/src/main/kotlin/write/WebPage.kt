package com.cleanfolder.app.write

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/** An HTML or SVG file as a page. It is strange data: nothing in it runs, and it loads nothing. */
internal object WebPage {
    private const val RULES =
        "default-src 'none'; style-src 'unsafe-inline'; img-src data:; font-src data:; media-src data:; " +
            "base-uri 'none'; form-action 'none'"

    /** The rules come before anything of the file, so nothing in it can come before them. */
    fun safe(text: String) =
        "<!DOCTYPE html><meta charset=\"utf-8\"><meta http-equiv=\"Content-Security-Policy\" content=\"$RULES\">" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">$text"

    /** [onGone]: this phone cannot show pages, or the page was too much for it. */
    fun view(
        context: Context,
        onLink: (String) -> Unit,
        onGone: () -> Unit,
    ): View =
        try {
            WebView(context).apply {
                close(settings)
                webViewClient = Guard(onLink, onGone)
            }
        } catch (_: RuntimeException) {
            View(context).apply { post(onGone) } // Android has it in an app of its own, which can be missing
        }

    @SuppressLint("SetJavaScriptEnabled")
    private fun close(settings: WebSettings) =
        settings.run {
            javaScriptEnabled = false
            blockNetworkLoads = true
            allowFileAccess = false
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_NO_CACHE
            builtInZoomControls = true
            displayZoomControls = false
        }

    fun show(
        view: View,
        text: String,
    ) {
        if (view !is WebView || view.tag == text) return
        view.tag = text
        view.loadDataWithBaseURL(null, safe(text), "text/html", "utf-8", null)
    }

    /** The page may go nowhere by itself. Where a touch leads, the person is asked first. */
    private class Guard(
        private val onLink: (String) -> Unit,
        private val onGone: () -> Unit,
    ) : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            if (request.hasGesture()) onLink(request.url.toString())
            return true
        }

        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ) = WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

        /** Otherwise Android would end the whole app. */
        override fun onRenderProcessGone(
            view: WebView,
            detail: RenderProcessGoneDetail,
        ): Boolean {
            view.post(onGone)
            return true
        }
    }
}

/** Only these lead out of the app. */
internal fun isAddress(link: String) =
    listOf("https://", "http://", "mailto:").any { link.startsWith(it, ignoreCase = true) }
