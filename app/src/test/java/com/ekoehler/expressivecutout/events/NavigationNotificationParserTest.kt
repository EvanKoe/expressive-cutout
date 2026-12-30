package com.ekoehler.expressivecutout.events

import android.app.Notification
import com.ekoehler.expressivecutout.core.NavigationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [NavigationNotificationParser] across both Simplified Chinese and English
 * locale string tables.
 */
class NavigationNotificationParserTest {

    /** Simplified Chinese fixture mirroring `res/values-b+zh+Hans/strings.xml`. */
    private val zhStrings = NavigationLocaleStrings(
        navKeywords = listOf(
            "导航", "驾车", "步行", "骑行", "左转", "右转", "直行", "掉头", "环岛",
            "出口", "进入", "前方", "剩余", "预计", "到达", "路线", "车道", "高架",
            "靠左", "靠右", "调头", "目的地", "米后", "公里后",
        ),
        nonNavKeywords = listOf("离线地图", "下载完成", "正在下载", "版本更新", "安装包", "优惠券", "活动"),
        activeOverrideKeywords = listOf("导航中", "结束导航"),
        stopActionKeywords = listOf("结束", "退出", "停止"),
        turnShortKeywords = listOf("左转", "右转", "掉头", "调头", "直行", "靠左", "靠右", "环岛", "出口", "到达"),
        kmUnits = listOf("公里", "千米", "km"),
        meterUnits = listOf("米", "m"),
        hourUnits = listOf("小时", "时", "h"),
        minuteUnits = listOf("分钟", "分", "min"),
        timePrefixes = listOf("剩余", "剩", "约"),
        titlePrefixesToStrip = listOf("高德地图", "正在导航", "导航中"),
        walkingModeKeywords = listOf("步行"),
        cyclingModeKeywords = listOf("骑行", "自行车", "电动车"),
        drivingModeKeywords = listOf("驾车", "车道", "高速", "高架"),
        compactTimeHoursTemplate = "剩%1\$s时",
        compactTimeMinutesTemplate = "剩%1\$s分",
        compactFallback = "导航中",
        defaultTitleAmap = "高德导航中",
        defaultTitleGeneric = "正在导航",
    )

    /** English fixture mirroring `res/values/strings.xml`. */
    private val enStrings = NavigationLocaleStrings(
        navKeywords = listOf(
            "navigation", "driving", "walking", "cycling", "turn left", "turn right",
            "head ", "continue", "exit", "arriving", "eta", "roundabout", "u-turn", "destination",
        ),
        nonNavKeywords = listOf("offline map", "download complete", "downloading", "version update", "coupon", "promotion"),
        activeOverrideKeywords = listOf("navigating", "exit navigation", "stop navigation"),
        stopActionKeywords = listOf("end", "exit", "stop"),
        turnShortKeywords = listOf("turn left", "turn right", "u-turn", "straight", "keep left", "keep right", "roundabout", "exit", "arriving"),
        kmUnits = listOf("km", "kilometers", "kilometres"),
        meterUnits = listOf("m", "meters", "metres"),
        hourUnits = listOf("h", "hr", "hrs", "hour", "hours"),
        minuteUnits = listOf("min", "mins", "minute", "minutes"),
        timePrefixes = listOf("left", "about", "eta"),
        titlePrefixesToStrip = listOf("Amap", "Navigating", "Navigation"),
        walkingModeKeywords = listOf("walking", "walk"),
        cyclingModeKeywords = listOf("cycling", "bike", "bicycle", "e-bike"),
        drivingModeKeywords = listOf("driving", "drive", "lane", "highway", "expressway"),
        compactTimeHoursTemplate = "%1\$sh",
        compactTimeMinutesTemplate = "%1\$sm",
        compactFallback = "Nav",
        defaultTitleAmap = "Amap navigation",
        defaultTitleGeneric = "Navigating",
    )

    @Test
    fun recognisesAmapDrivingWalkingAndCyclingNotifications() {
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = Notification.CATEGORY_SERVICE,
                texts = listOf("前方200米左转进入建国门外大街", "剩余6.2公里 · 15分钟"),
                actionTitles = listOf("结束导航"),
                strings = zhStrings,
            ),
        )
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = null,
                texts = listOf("步行导航中", "前方50米右转"),
                actionTitles = emptyList(),
                strings = zhStrings,
            ),
        )
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = null,
                texts = listOf("骑行导航 · 剩余1.4公里"),
                actionTitles = emptyList(),
                strings = zhStrings,
            ),
        )
    }

    @Test
    fun recognisesEnglishNavigationNotifications() {
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = "com.google.android.apps.maps",
                category = Notification.CATEGORY_SERVICE,
                texts = listOf("Turn left in 250 m", "12 min remaining"),
                actionTitles = listOf("Exit navigation"),
                strings = enStrings,
            ),
        )
        assertEquals(
            "250m",
            NavigationNotificationParser.extractCompactCue(
                title = "Turn left in 250 m",
                subtitle = "12 min remaining",
                strings = enStrings,
            ),
        )
        assertEquals(
            "12m",
            NavigationNotificationParser.extractCompactCue(
                title = "Navigating",
                subtitle = "12 min left",
                strings = enStrings,
            ),
        )
    }

    @Test
    fun ignoresNonNavigationAmapDownloads() {
        assertFalse(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = Notification.CATEGORY_PROGRESS,
                texts = listOf("离线地图下载", "正在下载北京地图 45%"),
                actionTitles = emptyList(),
                strings = zhStrings,
            ),
        )
    }

    @Test
    fun extractsConciseCompactCueForIslandPill() {
        assertEquals(
            "200m",
            NavigationNotificationParser.extractCompactCue(
                title = "前方200米左转进入建国门外大街",
                subtitle = "剩余6.2公里 · 15分钟",
                strings = zhStrings,
            ),
        )
        assertEquals(
            "1.5km",
            NavigationNotificationParser.extractCompactCue(
                title = "沿三环主路直行1.5公里",
                subtitle = "预计14:20到达",
                strings = zhStrings,
            ),
        )
        assertEquals(
            "左转",
            NavigationNotificationParser.extractCompactCue(
                title = "前方路口请左转",
                subtitle = "剩余10分钟",
                strings = zhStrings,
            ),
        )
        assertEquals(
            "剩12分",
            NavigationNotificationParser.extractCompactCue(
                title = "高德地图导航中",
                subtitle = "剩余12分钟到达目的地",
                strings = zhStrings,
            ),
        )
    }

    @Test
    fun detectsTravelModesAccurately() {
        assertEquals(NavigationMode.WALKING, NavigationNotificationParser.detectMode(listOf("步行导航中", "前方100米"), zhStrings))
        assertEquals(NavigationMode.CYCLING, NavigationNotificationParser.detectMode(listOf("骑行导航", "剩余2.1公里"), zhStrings))
        assertEquals(NavigationMode.DRIVING, NavigationNotificationParser.detectMode(listOf("驾车导航", "走右侧车道"), zhStrings))
        assertEquals(NavigationMode.WALKING, NavigationNotificationParser.detectMode(listOf("Walking route", "100 m"), enStrings))
        assertEquals(NavigationMode.CYCLING, NavigationNotificationParser.detectMode(listOf("Cycling route", "2 km"), enStrings))
    }
}
