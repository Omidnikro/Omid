package com.example.network

import com.example.model.CarrierProfile
import com.example.model.DnsCategory
import com.example.model.DnsProtocol
import com.example.model.DnsServer
import com.example.model.SmartTargetMode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import java.util.concurrent.atomic.AtomicInteger

data class SmartServerCandidate(
    val server: DnsServer,
    val latencyMs: Long,
    val score: Int,
    val clashRoyaleResolved: Boolean,
    val usesDoh: Boolean,
    val reasonFa: String,
)

enum class SmartConnectPhase {
    IDLE,
    SCANNING,
    SELECTING,
    CONNECTED,
    FAILED,
}

data class SmartConnectState(
    val phase: SmartConnectPhase = SmartConnectPhase.IDLE,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val statusMessageFa: String = "",
    val bestCandidate: SmartServerCandidate? = null,
    val rankedCandidates: List<SmartServerCandidate> = emptyList(),
)

/**
 * Multi-stage Smart Connect scoring engine.
 * Probes either Clash Royale domains (GAMING mode) or broad sanctioned service domains
 * (ALL_SANCTIONED mode) using real RFC-1035 DNS / DoH queries.
 */
object SmartConnectEngine {

    fun scanAndRank(
        servers: List<DnsServer>,
        preferredProtocol: DnsProtocol,
        targetMode: SmartTargetMode = SmartTargetMode.ALL_SANCTIONED,
        carrierProfile: CarrierProfile = CarrierProfile.OTHER_CELLULAR,
    ): Flow<SmartConnectState> = channelFlow {
        if (servers.isEmpty()) {
            send(
                SmartConnectState(
                    phase = SmartConnectPhase.FAILED,
                    statusMessageFa = "هیچ سروری برای بررسی یافت نشد",
                )
            )
            return@channelFlow
        }

        val probe1 = if (targetMode == SmartTargetMode.GAMING) "clashroyale.com" else "github.com"
        val probe2 = if (targetMode == SmartTargetMode.GAMING) "game.clashroyaleapp.com" else "play.google.com"
        val probe3 = if (targetMode == SmartTargetMode.ALL_SANCTIONED) "clashroyale.com" else null

        val total = servers.size
        val doneCount = AtomicInteger(0)
        val collected = mutableListOf<SmartServerCandidate>()

        val scanLabel = if (targetMode == SmartTargetMode.GAMING) {
            "در حال بررسی $total سرور برای کلش رویال..."
        } else {
            "در حال بررسی $total سرور ضد تحریم برای همه برنامه‌ها و بازی‌ها..."
        }

        send(
            SmartConnectState(
                phase = SmartConnectPhase.SCANNING,
                scannedCount = 0,
                totalCount = total,
                statusMessageFa = scanLabel,
            )
        )

        coroutineScope {
            val jobs = servers.map { server ->
                async {
                    val useDoh = preferredProtocol == DnsProtocol.DOH && !server.dohUrl.isNullOrBlank()
                    val activeProto = if (useDoh) DnsProtocol.DOH else DnsProtocol.UDP

                    val stage1 = NetworkDiagnostics.queryDns(
                        server = server,
                        domain = probe1,
                        protocol = activeProto,
                        timeoutMs = 1700,
                    )
                    val stage2 = if (stage1.latencyMs != null) {
                        NetworkDiagnostics.queryDns(
                            server = server,
                            domain = probe2,
                            protocol = activeProto,
                            timeoutMs = 1500,
                        )
                    } else null
                    val stage3 = if (probe3 != null && stage1.latencyMs != null) {
                        NetworkDiagnostics.queryDns(
                            server = server,
                            domain = probe3,
                            protocol = activeProto,
                            timeoutMs = 1500,
                        )
                    } else null

                    val latencies = listOfNotNull(stage1.latencyMs, stage2?.latencyMs, stage3?.latencyMs)
                    val resolvedCount = listOf(stage1.success, stage2?.success == true, stage3?.success == true).count { it }
                    val avgLatency = if (latencies.isNotEmpty()) latencies.average().toLong() else null

                    val candidate = if (avgLatency != null && resolvedCount > 0) {
                        val score = computeScore(
                            server = server,
                            avgLatencyMs = avgLatency,
                            resolvedCount = resolvedCount,
                            totalProbes = if (probe3 != null) 3 else 2,
                            targetMode = targetMode,
                            carrierProfile = carrierProfile,
                            usesDoh = useDoh,
                        )
                        val reason = buildReasonFa(
                            server = server,
                            resolvedCount = resolvedCount,
                            totalProbes = if (probe3 != null) 3 else 2,
                            avgLatencyMs = avgLatency,
                            targetMode = targetMode,
                            usesDoh = useDoh,
                        )
                        SmartServerCandidate(
                            server = server,
                            latencyMs = avgLatency,
                            score = score,
                            clashRoyaleResolved = resolvedCount >= 2,
                            usesDoh = useDoh,
                            reasonFa = reason,
                        )
                    } else {
                        null
                    }

                    val finished = doneCount.incrementAndGet()
                    val snapshot = synchronized(collected) {
                        if (candidate != null) collected.add(candidate)
                        collected.sortedByDescending { it.score }
                    }
                    val currentBest = snapshot.firstOrNull()
                    send(
                        SmartConnectState(
                            phase = SmartConnectPhase.SCANNING,
                            scannedCount = finished,
                            totalCount = total,
                            statusMessageFa = if (currentBest != null) {
                                "بهترین سرور تا این لحظه: ${currentBest.server.nameFa} (${currentBest.latencyMs} ms)"
                            } else {
                                "در حال اسکن سرور $finished از $total..."
                            },
                            bestCandidate = currentBest,
                            rankedCandidates = snapshot.take(5),
                        )
                    )
                    candidate
                }
            }
            jobs.awaitAll()
        }

        val finalRanked = synchronized(collected) {
            collected.sortedByDescending { it.score }
        }
        val winner = finalRanked.firstOrNull()

        if (winner == null) {
            send(
                SmartConnectState(
                    phase = SmartConnectPhase.FAILED,
                    scannedCount = total,
                    totalCount = total,
                    statusMessageFa = "هیچ سروری پاسخ نداد. اتصال اینترنت را بررسی کنید.",
                )
            )
        } else {
            send(
                SmartConnectState(
                    phase = SmartConnectPhase.SELECTING,
                    scannedCount = total,
                    totalCount = total,
                    statusMessageFa = "انتخاب خودکار: ${winner.server.nameFa} (${winner.latencyMs} ms)",
                    bestCandidate = winner,
                    rankedCandidates = finalRanked.take(5),
                )
            )
        }
    }

    private fun computeScore(
        server: DnsServer,
        avgLatencyMs: Long,
        resolvedCount: Int,
        totalProbes: Int,
        targetMode: SmartTargetMode,
        carrierProfile: CarrierProfile,
        usesDoh: Boolean,
    ): Int {
        var score = 100
        score -= (avgLatencyMs / 4L).toInt().coerceAtMost(55)
        score += (resolvedCount * 45) / totalProbes

        when (targetMode) {
            SmartTargetMode.ALL_SANCTIONED -> when (server.category) {
                DnsCategory.ANTI_SANCTION -> score += 32
                DnsCategory.GAMING -> score += 24
                DnsCategory.CUSTOM -> score += 12
                DnsCategory.GLOBAL -> score += 0
                DnsCategory.ALL -> Unit
            }
            SmartTargetMode.GAMING -> when (server.category) {
                DnsCategory.GAMING -> score += 32
                DnsCategory.ANTI_SANCTION -> score += 24
                DnsCategory.CUSTOM -> score += 10
                DnsCategory.GLOBAL -> score += 0
                DnsCategory.ALL -> Unit
            }
        }
        // Subtle carrier affinity bonus (real measured ping & resolution still dominate)
        val carrierRank = carrierProfile.preferredServerIds.indexOf(server.id)
        if (carrierRank >= 0) {
            score += (12 - carrierRank * 2).coerceAtLeast(2)
        }
        if (usesDoh) score += 8
        return score.coerceAtLeast(1)
    }

    private fun buildReasonFa(
        server: DnsServer,
        resolvedCount: Int,
        totalProbes: Int,
        avgLatencyMs: Long,
        targetMode: SmartTargetMode,
        usesDoh: Boolean,
    ): String {
        val parts = mutableListOf<String>()
        when (server.category) {
            DnsCategory.ANTI_SANCTION -> parts.add("ضد تحریم")
            DnsCategory.GAMING -> parts.add("تخصصی گیم")
            else -> parts.add("عمومی")
        }
        parts.add(
            if (resolvedCount == totalProbes) {
                if (targetMode == SmartTargetMode.GAMING) "کلش رویال تایید شد" else "همه دامنه‌ها تایید شد"
            } else {
                "$resolvedCount/$totalProbes پاسخ موفق"
            }
        )
        if (avgLatencyMs < 85L) parts.add("پینگ عالی")
        if (usesDoh) parts.add("DoH")
        return parts.joinToString(" • ")
    }
}
