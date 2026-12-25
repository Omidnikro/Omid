# Keep essential omidnikro VPN service and models during R8 shrinking
-keep class com.example.vpn.ArenaDnsVpnService { *; }
-keep class com.example.model.** { *; }

# Keep OkHttp platform warnings quiet
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
