# Jsoup uses reflection for some selectors and HTML parsing.
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
