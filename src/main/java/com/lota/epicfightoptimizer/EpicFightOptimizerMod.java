package com.lota.epicfightoptimizer;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(EpicFightOptimizerMod.MODID)
public final class EpicFightOptimizerMod {
    public static final String MODID = "epicfightoptimizer";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EpicFightOptimizerMod() {
        LOGGER.debug("Loaded {}", MODID);
    }
}
