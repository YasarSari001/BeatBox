package com.blackstack.beatbox

import com.blackstack.beatbox.performance.DisplayModeSpec
import com.blackstack.beatbox.performance.DisplayRefreshRateController
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class DisplayRefreshRateTest : StringSpec({

    "selects 120Hz over 60Hz at matching physical resolution" {
        val current = DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f)
        val supported = listOf(
            current,
            DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 90f),
            DisplayModeSpec(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f),
        )

        val chosen = DisplayRefreshRateController.selectBestHighRefreshMode(current, supported)
        chosen.shouldNotBeNull()
        chosen.modeId shouldBe 3
        chosen.refreshRate shouldBe 120f
    }

    "ignores higher refresh rate at a different physical resolution" {
        val current = DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f)
        val supported = listOf(
            current,
            DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f),
            DisplayModeSpec(modeId = 3, physicalWidth = 720, physicalHeight = 1600, refreshRate = 144f),
        )

        val chosen = DisplayRefreshRateController.selectBestHighRefreshMode(current, supported)
        chosen.shouldNotBeNull()
        chosen.modeId shouldBe 2
        chosen.refreshRate shouldBe 120f
    }

    "selects 144Hz and 165Hz when available at current resolution" {
        val current = DisplayModeSpec(modeId = 1, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 60f)
        val supported = listOf(
            current,
            DisplayModeSpec(modeId = 2, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 120f),
            DisplayModeSpec(modeId = 3, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 144f),
            DisplayModeSpec(modeId = 4, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 165f),
        )

        val chosen = DisplayRefreshRateController.selectBestHighRefreshMode(current, supported)
        chosen.shouldNotBeNull()
        chosen.modeId shouldBe 4
        chosen.refreshRate shouldBe 165f
    }

    "returns null on standard 60Hz-only displays" {
        val current = DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f)
        val supported = listOf(
            current,
            DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60.000004f),
        )

        DisplayRefreshRateController.selectBestHighRefreshMode(current, supported).shouldBeNull()
    }
})
