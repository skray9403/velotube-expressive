package com.velotube.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class PoTokenBundle(
    val visitorData: String,
    val poToken: String?,
    val mintedAtMs: Long
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        (nowMs - mintedAtMs) > 6L * 60L * 60L * 1000L
}

object PoTokenManager {
    private const val TAG = "PoTokenManager"
    private val appContextRef = AtomicReference<Context?>(null)
    private val cachedBundle = AtomicReference<PoTokenBundle?>(null)
    private val isMinting = AtomicBoolean(false)

    fun init(context: Context) {
        appContextRef.set(context.applicationContext)
    }

    fun getCachedBundle(): PoTokenBundle? {
        val b = cachedBundle.get() ?: return null
        return if (b.isExpired()) null else b
    }

    fun getOrFetchVisitorData(client: OkHttpClient): String? {
        getCachedBundle()?.visitorData?.takeIf { it.isNotBlank() }?.let { return it }
        return runCatching {
            val payload = """{"context":{"client":{"clientName":"WEB","clientVersion":"2.20250312.00.00","hl":"en","gl":"US"}}}"""
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .header("Content-Type", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                val vd = json.optJSONObject("responseContext")?.optString("visitorData")
                    ?.takeIf { it.isNotBlank() }
                if (vd != null) {
                    val prev = cachedBundle.get()
                    cachedBundle.set(PoTokenBundle(vd, prev?.poToken, System.currentTimeMillis()))
                }
                vd
            }
        }.getOrNull()
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun warmUpPoTokenAsync(videoId: String = "dQw4w9WgXcQ") {
        val existing = getCachedBundle()
        if (existing != null && !existing.poToken.isNullOrBlank()) return
        val ctx = appContextRef.get() ?: return
        if (!isMinting.compareAndSet(false, true)) return

        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            runCatching {
                CookieManager.getInstance()
                val wv = WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mediaPlaybackRequiresUserGesture = true
                }
                var closed = false
                fun closeWebView() {
                    if (closed) return
                    closed = true
                    isMinting.set(false)
                    runCatching {
                        wv.stopLoading()
                        wv.destroy()
                    }
                }
                wv.addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onTokens(visitorData: String?, poToken: String?) {
                        val vd = visitorData?.takeIf { it.isNotBlank() } ?: cachedBundle.get()?.visitorData.orEmpty()
                        val pt = poToken?.takeIf { it.isNotBlank() }
                        if (vd.isNotBlank() || pt != null) {
                            cachedBundle.set(PoTokenBundle(vd, pt, System.currentTimeMillis()))
                            Log.i(TAG, "Minted headless PoToken bundle (hasToken=${pt != null})")
                        }
                        mainHandler.post { closeWebView() }
                    }
                }, "VeloPoBridge")

                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        val js = """
                            (function() {
                              try {
                                var cfg = window.ytcfg && window.ytcfg.data_ ? window.ytcfg.data_ : {};
                                var vd = cfg.VISITOR_DATA || (cfg.INNERTUBE_CONTEXT && cfg.INNERTUBE_CONTEXT.client && cfg.INNERTUBE_CONTEXT.client.visitorData) || "";
                                var pt = cfg.PO_TOKEN || cfg.BOTGUARD_PO_TOKEN || "";
                                VeloPoBridge.onTokens(vd, pt);
                              } catch (e) {
                                VeloPoBridge.onTokens("", "");
                              }
                            })();
                        """.trimIndent()
                        view?.evaluateJavascript(js, null)
                    }
                }
                wv.loadUrl("https://www.youtube.com/embed/$videoId?autoplay=0&controls=0")
                mainHandler.postDelayed({ closeWebView() }, 4500L)
            }.onFailure {
                isMinting.set(false)
                Log.w(TAG, "Headless PoToken WebView skipped: ${it.message}")
            }
        }
    }
}
