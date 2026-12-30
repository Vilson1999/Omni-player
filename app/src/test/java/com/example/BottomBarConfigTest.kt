package com.example

import com.example.data.BottomBarConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarConfigTest {

    @Test
    fun `sanitize removes unknown duplicates and never returns empty`() {
        assertEquals(
            listOf(BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VIDEOS),
            BottomBarConfig.sanitize(
                listOf("unknown", BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VIDEOS, BottomBarConfig.TAB_AUDIO),
            ),
        )
        assertEquals(
            listOf(BottomBarConfig.TAB_VIDEOS),
            BottomBarConfig.sanitize(emptyList()),
        )
        assertEquals(
            listOf(BottomBarConfig.TAB_VIDEOS),
            BottomBarConfig.sanitize(listOf("invalid")),
        )
    }

    @Test
    fun `addTab appends valid missing tab and ignores duplicates or unknown`() {
        val base = listOf(BottomBarConfig.TAB_VIDEOS, BottomBarConfig.TAB_AUDIO)
        assertEquals(
            listOf(BottomBarConfig.TAB_VIDEOS, BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VAULT),
            BottomBarConfig.addTab(base, BottomBarConfig.TAB_VAULT),
        )
        assertEquals(base, BottomBarConfig.addTab(base, BottomBarConfig.TAB_AUDIO))
        assertEquals(base, BottomBarConfig.addTab(base, "bogus"))
    }

    @Test
    fun `removeTab deletes requested tab but preserves last remaining tab`() {
        val base = listOf(BottomBarConfig.TAB_VIDEOS, BottomBarConfig.TAB_SETTINGS)
        assertEquals(
            listOf(BottomBarConfig.TAB_VIDEOS),
            BottomBarConfig.removeTab(base, BottomBarConfig.TAB_SETTINGS),
        )
        assertEquals(
            listOf(BottomBarConfig.TAB_VIDEOS),
            BottomBarConfig.removeTab(listOf(BottomBarConfig.TAB_VIDEOS), BottomBarConfig.TAB_VIDEOS),
        )
    }

    @Test
    fun `moveTab reorders within bounds`() {
        val base = BottomBarConfig.DEFAULT_TABS
        assertEquals(
            listOf(
                BottomBarConfig.TAB_AUDIO,
                BottomBarConfig.TAB_VIDEOS,
                BottomBarConfig.TAB_VAULT,
                BottomBarConfig.TAB_SETTINGS,
            ),
            BottomBarConfig.moveTab(base, BottomBarConfig.TAB_AUDIO, -1),
        )
        assertEquals(
            listOf(
                BottomBarConfig.TAB_VIDEOS,
                BottomBarConfig.TAB_VAULT,
                BottomBarConfig.TAB_AUDIO,
                BottomBarConfig.TAB_SETTINGS,
            ),
            BottomBarConfig.moveTab(base, BottomBarConfig.TAB_AUDIO, 1),
        )
        assertEquals(base, BottomBarConfig.moveTab(base, BottomBarConfig.TAB_VIDEOS, -5))
        assertEquals(base, BottomBarConfig.moveTab(base, BottomBarConfig.TAB_SETTINGS, 5))
        assertEquals(base, BottomBarConfig.moveTab(base, "missing", 1))
    }
}
