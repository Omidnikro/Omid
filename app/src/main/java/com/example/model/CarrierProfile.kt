package com.example.model

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

enum class CarrierProfile(
    val titleFa: String,
    val preferredServerIds: List<String>,
    val recommendedMtu: Int,
    val prefersDohFallback: Boolean,
    val tipFa: String,
) {
    HAMRAH_AVAL(
        titleFa = "همراه اول",
        preferredServerIds = listOf("electro", "radar", "dns403", "shecan", "shelter", "begzar"),
        recommendedMtu = 1400,
        prefersDohFallback = false,
        tipFa = "همراه اول: MTU 1400 • الکترو و رادار گیم برای کلش رویال، ۴۰۳ و شکن برای همه برنامه‌ها.",
    ),
    IRANCELL(
        titleFa = "ایرانسل / TD-LTE",
        preferredServerIds = listOf("radar", "electro", "dns403", "shecan", "shelter", "begzar", "adguard"),
        recommendedMtu = 1380,
        prefersDohFallback = true,
        tipFa = "ایرانسل (4G/5G/TD-LTE): MTU 1380 • رادار گیم و الکترو با سوییچ خودکار DoH فعال است.",
    ),
    RIGHTEL(
        titleFa = "رایتل",
        preferredServerIds = listOf("shecan", "shelter", "electro", "dns403", "begzar", "radar", "adguard"),
        recommendedMtu = 1360,
        prefersDohFallback = true,
        tipFa = "رایتل (3G/4G/5G): MTU 1360 • اولویت شکن و شلتر با پشتیبانی DoH برای عبور از اختلال پورت ۵۳.",
    ),
    SHATEL_MOBILE(
        titleFa = "شاتل موبایل",
        preferredServerIds = listOf("dns403", "shecan", "electro", "shelter", "radar", "begzar"),
        recommendedMtu = 1400,
        prefersDohFallback = false,
        tipFa = "شاتل موبایل: MTU 1400 • ۴۰۳ آنلاین و شکن عملکرد بسیار پایداری دارند.",
    ),
    WIFI_FIXED(
        titleFa = "وای‌فای / ثابت",
        preferredServerIds = listOf("dns403", "shecan", "shelter", "electro", "begzar", "radar", "adguard"),
        recommendedMtu = 1420,
        prefersDohFallback = false,
        tipFa = "ثابت (مخابرات/شاتل/آسیاتک): MTU 1420 • اگر از مودم ایرانسل یا رایتل استفاده می‌کنید، دستی انتخاب کنید.",
    ),
    OTHER_CELLULAR(
        titleFa = "اینترنت همراه",
        preferredServerIds = listOf("electro", "shecan", "dns403", "shelter", "radar", "begzar"),
        recommendedMtu = 1380,
        prefersDohFallback = true,
        tipFa = "اینترنت همراه: MTU 1380 • اتصال هوشمند سریع‌ترین سرور ضد تحریم را انتخاب می‌کند.",
    ),
    OFFLINE(
        titleFa = "آفلاین",
        preferredServerIds = listOf("electro", "shecan", "dns403"),
        recommendedMtu = 1400,
        prefersDohFallback = false,
        tipFa = "اتصال اینترنت دستگاه برقرار نیست.",
    ),
}

object CarrierDetector {

    /**
     * Detects active transport and mobile data operator using non-privileged APIs.
     * Supports dual-SIM data subscription lookup and Rightel national roaming detection.
     */
    fun detect(context: Context): Pair<NetworkSummary, CarrierProfile> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkSummary(false, "نامشخص", false) to CarrierProfile.OTHER_CELLULAR

        val network = cm.activeNetwork
            ?: return NetworkSummary(false, "آفلاین", false) to CarrierProfile.OFFLINE
        val caps = cm.getNetworkCapabilities(network)
            ?: return NetworkSummary(false, "آفلاین", false) to CarrierProfile.OFFLINE

        val isOnline = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)

        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                NetworkSummary(isOnline, "وای‌فای", hasVpn) to CarrierProfile.WIFI_FIXED
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                NetworkSummary(isOnline, "اترنت", hasVpn) to CarrierProfile.WIFI_FIXED
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val carrier = detectCellularCarrier(context)
                NetworkSummary(isOnline, carrier.titleFa, hasVpn) to carrier
            }
            else -> {
                val fallbackLabel = if (hasVpn) "VPN فعال" else "متصل"
                NetworkSummary(isOnline, fallbackLabel, hasVpn) to CarrierProfile.OTHER_CELLULAR
            }
        }
    }

    private fun detectCellularCarrier(context: Context): CarrierProfile {
        val baseTm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return CarrierProfile.OTHER_CELLULAR

        // Prefer the active mobile data SIM on dual-SIM devices (API 24+)
        val dataSubId = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }
            .getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        val tm = if (dataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
        ) {
            runCatching { baseTm.createForSubscriptionId(dataSubId) }.getOrDefault(baseTm)
        } else {
            baseTm
        }

        val simMccMnc = runCatching { tm.simOperator.orEmpty() }.getOrDefault("")
        val netMccMnc = runCatching { tm.networkOperator.orEmpty() }.getOrDefault("")
        val combinedName = runCatching {
            (tm.simOperatorName.orEmpty() + " " + tm.networkOperatorName.orEmpty()).lowercase()
        }.getOrDefault("")

        // Check SIM operator first so Rightel national roaming on MCI still maps to RIGHTEL profile
        return when {
            simMccMnc == "43220" || netMccMnc == "43220" ||
                combinedName.contains("rightel") || combinedName.contains("rgt") ||
                combinedName.contains("432-20") || combinedName.contains("ir-20") ||
                combinedName.contains("رایتل") -> CarrierProfile.RIGHTEL

            simMccMnc == "43235" || netMccMnc == "43235" ||
                combinedName.contains("irancell") || combinedName.contains("mtn") ||
                combinedName.contains("432-35") || combinedName.contains("ir-35") ||
                combinedName.contains("ایرانسل") -> CarrierProfile.IRANCELL

            simMccMnc == "43211" || netMccMnc == "43211" ||
                combinedName.contains("mci") || combinedName.contains("hamrah") ||
                combinedName.contains("432-11") || combinedName.contains("ir-11") ||
                combinedName.contains("همراه") -> CarrierProfile.HAMRAH_AVAL

            simMccMnc == "43208" || netMccMnc == "43208" ||
                combinedName.contains("shatel") || combinedName.contains("شاتل") -> CarrierProfile.SHATEL_MOBILE

            else -> CarrierProfile.OTHER_CELLULAR
        }
    }
}
