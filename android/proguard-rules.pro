# libGDX calls these from native code or by reflection.
-dontwarn com.badlogic.gdx.jnigen.**
-keep class com.badlogic.gdx.backends.android.AndroidInput* { <init>(...); }
-keepclassmembers class com.badlogic.gdx.graphics.g2d.freetype.** { native <methods>; }
-keep class com.badlogic.gdx.graphics.g2d.freetype.FreeType** { *; }
-keepattributes SourceFile,LineNumberTable
