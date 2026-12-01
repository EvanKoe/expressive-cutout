package com.ekoehler.expressivecutout.events

import android.app.Notification
import com.ekoehler.expressivecutout.core.NavigationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationNotificationParserTest {

    @Test
    fun recognisesAmapDrivingWalkingAndCyclingNotifications() {
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = Notification.CATEGORY_SERVICE,
                texts = listOf("前方200米左转进入建国门外大街", "剩余6.2公里 · 15分钟"),
                actionTitles = listOf("结束导航"),
            ),
        )
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = null,
                texts = listOf("步行导航中", "前方50米右转"),
                actionTitles = emptyList(),
            ),
        )
        assertTrue(
            NavigationNotificationParser.looksLikeNavigation(
                packageName = NavigationNotificationParser.AMAP_PACKAGE,
                category = null,
                texts = listOf("骑行导航 · 剩余1.4公里"),
                actionTitles = emptyList(),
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
            ),
        )
        assertEquals(
            "1.5km",
            NavigationNotificationParser.extractCompactCue(
                title = "沿三环主路直行1.5公里",
                subtitle = "预计14:20到达",
            ),
        )
        assertEquals(
            "左转",
            NavigationNotificationParser.extractCompactCue(
                title = "前方路口请左转",
                subtitle = "剩余10分钟",
            ),
        )
        assertEquals(
            "剩12分",
            NavigationNotificationParser.extractCompactCue(
                title = "高德地图导航中",
                subtitle = "剩余12分钟到达目的地",
            ),
        )
    }

    @Test
    fun detectsTravelModesAccurately() {
        assertEquals(NavigationMode.WALKING, NavigationNotificationParser.detectMode(listOf("步行导航中", "前方100米")))
        assertEquals(NavigationMode.CYCLING, NavigationNotificationParser.detectMode(listOf("骑行导航", "剩余2.1公里")))
        assertEquals(NavigationMode.DRIVING, NavigationNotificationParser.detectMode(listOf("驾车导航", "走右侧车道")))
    }
}
