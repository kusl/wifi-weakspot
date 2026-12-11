package com.github.kusl.wifiweakspot.core.i18n

import com.github.kusl.wifiweakspot.core.database.entities.SpeedTestResultEntity
import com.github.kusl.wifiweakspot.core.i18n.es.EsStrings
import com.github.kusl.wifiweakspot.core.i18n.ja.JaStrings
import com.github.kusl.wifiweakspot.core.lan.identify
import com.github.kusl.wifiweakspot.core.model.NetworkStatus
import com.github.kusl.wifiweakspot.core.model.lan.LanDevice
import com.github.kusl.wifiweakspot.core.rooms.RoomReading
import com.github.kusl.wifiweakspot.core.rooms.coverageSummary
import com.github.kusl.wifiweakspot.core.router.LinkVerdict
import com.github.kusl.wifiweakspot.core.util.fixed
import com.github.kusl.wifiweakspot.core.util.nowMillis
import com.github.kusl.wifiweakspot.core.util.relativeTime
import com.github.kusl.wifiweakspot.core.wifi.SignalQuality
import com.github.kusl.wifiweakspot.feature.analyze.ChannelScore
import com.github.kusl.wifiweakspot.feature.analyze.TrafficRating
import com.github.kusl.wifiweakspot.feature.analyze.channelHint
import com.github.kusl.wifiweakspot.feature.history.RouterTestPoint
import com.github.kusl.wifiweakspot.feature.history.buildHistory
import com.github.kusl.wifiweakspot.feature.history.dayLabel
import com.github.kusl.wifiweakspot.feature.history.trendInsight
import com.github.kusl.wifiweakspot.feature.overview.connectionAdvice
import com.github.kusl.wifiweakspot.feature.tools.PingSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalStringsMapperTest {
    @Test fun spanishAndJapaneseCatalogsStayThreadedThroughDomainMappers() {
        listOf<Strings>(EsStrings, JaStrings).forEach { strings ->
            assertEquals(strings.domain.qualityExcellentLabel, SignalQuality.Excellent.label(strings))
            assertEquals(strings.domain.qualityExcellentHeadline, SignalQuality.Excellent.headline(strings))
            assertEquals(strings.domain.qualityExcellentExplanation, SignalQuality.Excellent.explanation(strings))
            assertEquals(strings.analyze.lowOverlap, TrafficRating.LOW.label(strings))
            assertEquals(strings.domain.verdictGreatHeadline, LinkVerdict.Great.headline(strings))
            assertEquals(strings.domain.verdictGreatExplanation, LinkVerdict.Great.explanation(strings))

            val speedTest = SpeedTestResultEntity(
                timestamp = 10L, downloadMbps = 100f, uploadMbps = 20f, pingMs = 12f,
                jitterMs = 1f, serverName = "example.test"
            )
            val history = buildHistory(emptyList(), emptyList(), emptyList(), listOf(speedTest), strings)
            assertEquals(strings.history.internetTitle(100f.fixed(0)), history.single().title)

            val points = listOf(
                RouterTestPoint(1L, 20f, LinkVerdict.Good),
                RouterTestPoint(2L, 20f, LinkVerdict.Good),
                RouterTestPoint(3L, 10f, LinkVerdict.Great)
            )
            assertEquals(strings.history.trendQuicker(20f.fixed(1)), trendInsight(points, strings))

            val disconnectedAdvice = connectionAdvice(NetworkStatus.Disconnected, strings)
            assertEquals(strings.survey.connectToYourWifi, disconnectedAdvice.title)
            assertEquals(strings.analyze.adviceNoWifiBody, disconnectedAdvice.explanation)

            val hint = channelHint(listOf(ChannelScore(channelNumber = 6, centerFreq = 2437, score = 0.0, recommendation = true)), null, strings)
            assertEquals(strings.analyze.suggestedChannel, hint?.label)

            val reading = RoomReading(
                id = "room", name = "Office", averageRssi = -85, minRssi = -88, linkSpeedMbps = 100,
                frequencyMhz = 2412, ssid = "Home", bssid = "aa:bb:cc:dd:ee:ff", samples = 4, timestamp = 10L
            )
            val coverage = coverageSummary(listOf(reading))
            assertEquals(strings.domain.coverageWeakInRoom("Office"), coverage.headline(strings))
            assertEquals(listOf(strings.domain.tipRouterPlacement), coverage.tips(strings))

            val router = LanDevice(
                ipAddress = "192.168.1.1", macAddress = null, hostname = null, vendor = null,
                lastSeen = 1L, isOnline = true, isTrusted = false, customName = null, openPorts = emptyList()
            ).identify("192.168.1.1", "192.168.1.2", strings)
            assertEquals(strings.common.yourRouter, router.name)

            val now = nowMillis()
            assertEquals(strings.common.justNow, relativeTime(now, now, strings))
            assertEquals(strings.history.today, dayLabel(now, now, strings))

            val ping = PingSummary(replies = listOf(4f, 5f), local = true)
            assertEquals(strings.tools.pingResponsive, ping.headline(strings))
            assertEquals(strings.tools.pingLocalExplanation, ping.explanation(strings))
        }
    }
}
