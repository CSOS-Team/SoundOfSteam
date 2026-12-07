package com.finchy.pipeorgans.init;

import com.finchy.pipeorgans.advancement.PipeGogglesTrigger;
import com.finchy.pipeorgans.advancement.SteamBaseTrigger;
import com.finchy.pipeorgans.advancement.WaterPipeTrigger;
import net.minecraft.advancements.CriteriaTriggers;

/**
 * Define all the custom advancement triggers here
 */
public class AllTriggers {

    public static final PipeGogglesTrigger PIPE_GOGGLES_TRIGGER =
            new PipeGogglesTrigger();
    public static final SteamBaseTrigger STEAM_BASE_TRIGGER =
            new SteamBaseTrigger();
    public static final WaterPipeTrigger WATER_PIPE_TRIGGER =
            new WaterPipeTrigger();

    public static void register() {
        CriteriaTriggers.register(PIPE_GOGGLES_TRIGGER);
        CriteriaTriggers.register(STEAM_BASE_TRIGGER);
        CriteriaTriggers.register(WATER_PIPE_TRIGGER);
    }

}

