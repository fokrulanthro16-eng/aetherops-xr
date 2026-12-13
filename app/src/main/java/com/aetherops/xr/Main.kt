package com.aetherops.xr

import com.aetherops.xr.content.HomeStage
import com.aetherops.xr.spatial.AETHEROPS_FULLSPACE_STAGE_ID
import com.aetherops.xr.spatial.FullSpaceWarRoomStage
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Immersion
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer {
            PicoTheme {
                HomeStage()
            }
        }

        Stage(
            id = AETHEROPS_FULLSPACE_STAGE_ID,
            immersion = Immersion.Default,
            upperLimbRenderMode = UpperLimbRenderMode.Visible,
        ) {
            FullSpaceWarRoomStage()
        }
    }
