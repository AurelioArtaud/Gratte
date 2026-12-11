package com.example.gratte

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Clip original du morceau, lu dans l'appli avec le lecteur intégrable de YouTube.
 * La page de résultats YouTube donne les identifiants des vidéos (pas de clé d'API) : on lit la première,
 * et on passe à la suivante si son auteur interdit la lecture hors de YouTube.
 */
object Yt {
    private const val UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36"
    private val cache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private val VIDEO = Regex("\"videoRenderer\":\\{\"videoId\":\"([A-Za-z0-9_-]{11})\"")

    /** Identifiants des vidéos d'une page de résultats, dans l'ordre, sans doublons. */
    fun parseIds(html: String): List<String> = VIDEO.findAll(html).map { it.groupValues[1] }.distinct().take(10).toList()

    fun cached(query: String): List<String>? = cache[query.lowercase()]

    fun search(query: String): List<String> = cache.getOrPut(query.lowercase()) {
        val c = URL("https://www.youtube.com/results?search_query=" + URLEncoder.encode(query, "UTF-8")).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "fr-FR,fr;q=0.9,en;q=0.8")
        c.setRequestProperty("Cookie", "SOCS=CAI") // évite la page de consentement aux cookies
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("YouTube a répondu ${c.responseCode}")
            parseIds(c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    /** Page du lecteur. [origin] identifie l'appli auprès de YouTube (sans elle, le lecteur refuse de s'ouvrir). */
    fun playerHtml(ids: List<String>, origin: String): String = """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{position:absolute;top:0;left:0;width:100%;height:100%}</style>
</head><body><div id="p"></div><script>
var ids=${ids.joinToString(",", "[", "]") { "'$it'" }},i=0,tries=0,p=null;
var t=document.createElement('script');t.src='https://www.youtube.com/iframe_api';document.head.appendChild(t);
function onYouTubeIframeAPIReady(){
  p=new YT.Player('p',{width:'100%',height:'100%',videoId:ids[0],
    playerVars:{autoplay:1,playsinline:1,rel:0,fs:0,origin:'$origin'},
    events:{onReady:function(e){e.target.playVideo()},onError:function(){tries++;if(tries>=ids.length){Gratte.failed()}else{go(i+1)}}}});
}
function go(n){i=n%ids.length;if(p)p.loadVideoById(ids[i]);}
function skip(){tries=0;go(i+1);}
function pause(){if(p&&p.pauseVideo)p.pauseVideo();}
</script></body></html>"""
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YtPlayer(query: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var ids by remember(query) { mutableStateOf<List<String>?>(Yt.cached(query)) }
    var error by remember(query) { mutableStateOf<String?>(null) }
    var web by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(query) {
        if (ids != null) return@LaunchedEffect
        val r = withContext(Dispatchers.IO) { runCatching { Yt.search(query) } }
        r.onSuccess { if (it.isEmpty()) error = "Aucune vidéo trouvée." else ids = it }
            .onFailure { error = "Impossible de joindre YouTube. Vérifie ta connexion." }
    }

    // Coupe le son quand l'appli passe en arrière-plan, et libère le lecteur en quittant le morceau.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) web?.evaluateJavascript("pause()", null) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    DisposableEffect(Unit) { onDispose { web?.apply { stopLoading(); loadUrl("about:blank"); destroy() } } }

    Column(Modifier.fillMaxWidth().background(Pal.card)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Original · YouTube", Modifier.weight(1f), color = Pal.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (ids != null && error == null) IconButton({ web?.evaluateJavascript("skip()", null) }) {
                Icon(Icons.Filled.SkipNext, "Autre vidéo", tint = Pal.ink)
            }
            IconButton({ openUrl(ctx, ytUrl(query)) }) { Icon(Icons.Filled.OpenInNew, "Ouvrir dans YouTube", tint = Pal.ink) }
            IconButton(onClose) { Icon(Icons.Filled.Close, "Fermer le clip", tint = Pal.ink) }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val list = ids
            when {
                error != null -> Text(error!!, Modifier.padding(24.dp), color = Color.White, textAlign = TextAlign.Center)
                list == null -> CircularProgressIndicator(color = Pal.accent)
                else -> AndroidView(
                    factory = { c ->
                        WebView(c).apply {
                            // Sans taille fixe, la WebView se croit « à la taille du contenu » : la page fait 0 px de haut et la vidéo est invisible.
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
                            setBackgroundColor(android.graphics.Color.BLACK)
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun failed() = post { error = "Ces vidéos ne peuvent être lues que sur YouTube : utilise le bouton ↗." }
                            }, "Gratte")
                            val origin = "https://" + c.packageName
                            loadDataWithBaseURL(origin, Yt.playerHtml(list, origin), "text/html", "utf-8", null)
                            web = this
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
