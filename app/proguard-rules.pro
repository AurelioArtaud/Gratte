
# Lecteur YouTube : méthodes appelées depuis le JavaScript de la page.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
