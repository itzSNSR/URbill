# URbill UI testing build.
# Minification is off. Keep rules stay here for the production build.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.snsr.urbill.state.** {
    *** Companion;
}
