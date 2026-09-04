package com.claudefix.battlemusicfix;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(BattleMusicFix.MOD_ID)
public class BattleMusicFix {

    public static final String MOD_ID = "battlemusicfix";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public BattleMusicFix() {
        LOGGER.info("Battle Music concurrency fix loaded (mixin will redirect BattleMusicInstance#tick's SoundManager.stop call)");
    }
}
