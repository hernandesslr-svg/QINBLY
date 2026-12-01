# Sem embaralhar nomes: mais seguro com as bibliotecas de vídeo, câmera, 3D e chamadas (LiveKit, MediaPipe, Filament).
-dontobfuscate
# Classes opcionais que as bibliotecas citam mas o app não usa não devem travar a compilação.
-dontwarn **
# Chamadas nativas (JNI) e callbacks que as bibliotecas chamam por nome.
-keepclasseswithmembernames class * { native <methods>; }
-keep class org.webrtc.** { *; }
-keep class livekit.org.webrtc.** { *; }
-keep class io.livekit.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
-keep class com.google.android.filament.** { *; }
-keep class com.google.mlkit.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
