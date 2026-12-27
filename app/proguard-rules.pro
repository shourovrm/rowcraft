# JNA finds these by reflection.
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class io.github.shourovrm.rowcraft.engine.** { *; }
-dontwarn java.awt.**
