package com.example.model

enum class DnsCategory(val titleFa: String) {
    ALL("همه"),
    ANTI_SANCTION("ضد تحریم"),
    GAMING("گیمینگ"),
    GLOBAL("جهانی"),
    CUSTOM("دلخواه"),
}

enum class DnsProtocol(val titleFa: String, val subtitleFa: String) {
    UDP("UDP مستقیم", "کمترین پینگ برای بازی آنلاین و کلش رویال"),
    DOH("DoH رمزنگاری‌شده", "عبور از مسموم‌سازی و اختلال DNS اپراتور"),
}

enum class RoutingScope(val titleFa: String, val subtitleFa: String) {
    SUPERCELL_ONLY("فقط بازی‌های سوپرسل", "اعمال DNS فقط روی کلش رویال و سایر بازی‌های سوپرسل"),
    ALL_APPS("همه برنامه‌های تحریم‌شده (کل دستگاه)", "اعمال DNS ضد تحریم روی تمام بازی‌ها، گوگل پلی، سایت‌ها و برنامه‌های تحریم‌شده"),
}

enum class SmartTargetMode(val titleFa: String) {
    ALL_SANCTIONED("همه برنامه‌ها"),
    GAMING("مخصوص کلش رویال"),
}

data class DnsServer(
    val id: String,
    val nameFa: String,
    val subtitle: String,
    val primaryDns: String,
    val secondaryDns: String,
    val dohUrl: String? = null,
    val category: DnsCategory,
    val isCustom: Boolean = false,
    val badgeFa: String = "",
    val pingMs: Long? = null,
    val isPinging: Boolean = false,
    val pingFailed: Boolean = false,
)

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR,
}

data class DnsQueryLog(
    val id: Long,
    val timestampMs: Long,
    val domain: String,
    val status: QueryStatus,
    val latencyMs: Long,
    val resolvedIp: String,
    val usedServer: String,
)

enum class QueryStatus {
    RESOLVED,
    FALLBACK,
    FAILED,
}

data class DiagnosticResult(
    val targetDomain: String,
    val serverName: String,
    val serverIp: String,
    val protocol: DnsProtocol,
    val latencyMs: Long?,
    val resolvedIps: List<String>,
    val rcodeName: String,
    val success: Boolean,
    val errorMessage: String? = null,
)

data class SupercellAppInfo(
    val packageName: String,
    val nameFa: String,
    val isInstalled: Boolean,
)

data class NetworkSummary(
    val isOnline: Boolean,
    val transportLabelFa: String,
    val hasActiveVpn: Boolean,
)

data class TcpCheckResult(
    val host: String,
    val labelFa: String,
    val latencyMs: Long?,
    val reachable: Boolean,
    val error: String? = null,
)

object PresetDnsServers {
    val SUPERCELL_PACKAGES = listOf(
        "com.supercell.clashroyale" to "کلش رویال",
        "com.supercell.clashofclans" to "کلش اف کلنز",
        "com.supercell.brawlstars" to "براول استارز",
        "com.supercell.hayday" to "هی دی",
        "com.supercell.squad" to "اسکواد باسترز",
    )

    val DEFAULT_SERVERS: List<DnsServer> = listOf(
        DnsServer(
            id = "electro",
            nameFa = "الکترو",
            subtitle = "Electro Gaming",
            primaryDns = "78.157.42.100",
            secondaryDns = "78.157.42.101",
            dohUrl = "https://dns.electrotm.org/dns-query",
            category = DnsCategory.GAMING,
            badgeFa = "پیشنهادی کلش رویال",
        ),
        DnsServer(
            id = "radar",
            nameFa = "رادار گیم",
            subtitle = "Radar Game",
            primaryDns = "10.202.10.10",
            secondaryDns = "10.202.10.11",
            dohUrl = null,
            category = DnsCategory.GAMING,
            badgeFa = "پینگ بسیار پایین",
        ),
        DnsServer(
            id = "shecan",
            nameFa = "شکن",
            subtitle = "Shecan Anti-Sanction",
            primaryDns = "178.22.122.100",
            secondaryDns = "185.51.200.2",
            dohUrl = "https://free.shecan.ir/dns-query",
            category = DnsCategory.ANTI_SANCTION,
            badgeFa = "رفع تحریم ایران",
        ),
        DnsServer(
            id = "dns403",
            nameFa = "۴۰۳ آنلاین",
            subtitle = "403.online",
            primaryDns = "10.202.10.202",
            secondaryDns = "10.202.10.102",
            dohUrl = null,
            category = DnsCategory.ANTI_SANCTION,
            badgeFa = "پایدار و ضد ۴۰۳",
        ),
        DnsServer(
            id = "shelter",
            nameFa = "شلتر",
            subtitle = "Shelter Anti-Sanction",
            primaryDns = "94.103.125.157",
            secondaryDns = "94.103.125.158",
            dohUrl = null,
            category = DnsCategory.ANTI_SANCTION,
            badgeFa = "پوشش اپراتورها",
        ),
        DnsServer(
            id = "begzar",
            nameFa = "بگذر",
            subtitle = "Begzar",
            primaryDns = "185.55.226.26",
            secondaryDns = "185.55.225.25",
            dohUrl = null,
            category = DnsCategory.ANTI_SANCTION,
            badgeFa = "مناسب شبکه موبایل",
        ),
        DnsServer(
            id = "cloudflare",
            nameFa = "کلودفلر",
            subtitle = "Cloudflare 1.1.1.1",
            primaryDns = "1.1.1.1",
            secondaryDns = "1.0.0.1",
            dohUrl = "https://cloudflare-dns.com/dns-query",
            category = DnsCategory.GLOBAL,
            badgeFa = "سریع‌ترین جهانی",
        ),
        DnsServer(
            id = "google",
            nameFa = "گوگل",
            subtitle = "Google Public DNS",
            primaryDns = "8.8.8.8",
            secondaryDns = "8.8.4.4",
            dohUrl = "https://dns.google/dns-query",
            category = DnsCategory.GLOBAL,
            badgeFa = "پایداری بالا",
        ),
        DnsServer(
            id = "adguard",
            nameFa = "ادگارد",
            subtitle = "AdGuard Clean DNS",
            primaryDns = "94.140.14.14",
            secondaryDns = "94.140.15.15",
            dohUrl = "https://dns.adguard-dns.com/dns-query",
            category = DnsCategory.GLOBAL,
            badgeFa = "حذف تبلیغات + DoH",
        ),
        DnsServer(
            id = "quad9",
            nameFa = "کواد ۹",
            subtitle = "Quad9 Secure",
            primaryDns = "9.9.9.9",
            secondaryDns = "149.112.112.112",
            dohUrl = "https://dns.quad9.net/dns-query",
            category = DnsCategory.GLOBAL,
            badgeFa = "ایمن و رمزنگاری‌شده",
        ),
    )
}
