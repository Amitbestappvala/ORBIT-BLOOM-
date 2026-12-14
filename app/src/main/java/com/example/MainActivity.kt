package com.example

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.MyApplicationTheme

private const val GAME_ASSET_URL = "file:///android_asset/index.html"
private val CosmicBgColor = Color(0xFF050914)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      MyApplicationTheme(darkTheme = true, dynamicColor = false) {
        OrbitBloomHostScreen(onExitApp = { finish() })
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrbitBloomHostScreen(onExitApp: () -> Unit) {
  val lifecycleOwner = LocalLifecycleOwner.current
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current
  val safeInsets = WindowInsets.safeDrawing

  val topInsetDp = with(density) { safeInsets.getTop(density).toDp().value }
  val bottomInsetDp = with(density) { safeInsets.getBottom(density).toDp().value }
  val leftInsetDp = with(density) { safeInsets.getLeft(density, layoutDirection).toDp().value }
  val rightInsetDp = with(density) { safeInsets.getRight(density, layoutDirection).toDp().value }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pageLoaded by remember { mutableStateOf(false) }

  fun applySafeInsetsToGame(view: WebView?) {
    if (view == null) return
    val script =
      "if (window.OrbitBloomHost && window.OrbitBloomHost.setSafeInsets) {" +
        "window.OrbitBloomHost.setSafeInsets($topInsetDp, $bottomInsetDp, $leftInsetDp, $rightInsetDp);" +
        "}"
    view.evaluateJavascript(script, null)
  }

  LaunchedEffect(pageLoaded, topInsetDp, bottomInsetDp, leftInsetDp, rightInsetDp) {
    if (pageLoaded) {
      applySafeInsetsToGame(webViewRef)
    }
  }

  DisposableEffect(lifecycleOwner, webViewRef) {
    val observer = LifecycleEventObserver { _, event ->
      val wv = webViewRef ?: return@LifecycleEventObserver
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          wv.evaluateJavascript("window.OrbitBloomHost && window.OrbitBloomHost.pause();", null)
          wv.onPause()
        }
        Lifecycle.Event.ON_RESUME -> {
          wv.onResume()
          wv.evaluateJavascript("window.OrbitBloomHost && window.OrbitBloomHost.resume();", null)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  BackHandler {
    val wv = webViewRef
    if (wv == null) {
      onExitApp()
    } else {
      wv.evaluateJavascript(
        "(function(){ return window.OrbitBloomHost ? window.OrbitBloomHost.handleBack() : false; })()"
      ) { result ->
        if (result != "true") {
          onExitApp()
        }
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CosmicBgColor)
  ) {
    AndroidView(
      modifier = Modifier
        .fillMaxSize()
        .testTag("orbit_bloom_webview"),
      factory = { context ->
        WebView(context).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
          setBackgroundColor(AndroidColor.parseColor("#050914"))
          overScrollMode = View.OVER_SCROLL_NEVER
          isVerticalScrollBarEnabled = false
          isHorizontalScrollBarEnabled = false
          isFocusable = true
          isFocusableInTouchMode = true

          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            allowFileAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
          }

          webChromeClient = WebChromeClient()
          webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val url = request?.url?.toString().orEmpty()
              return !url.startsWith("file:///android_asset/")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              pageLoaded = true
              applySafeInsetsToGame(view)
            }
          }

          loadUrl(GAME_ASSET_URL)
          webViewRef = this
        }
      },
      onRelease = { view ->
        view.stopLoading()
        view.destroy()
        if (webViewRef === view) {
          webViewRef = null
        }
      },
    )
  }
}
