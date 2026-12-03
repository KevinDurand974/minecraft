package dev.crackstick;

import dev.crackstick.content.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CrackStick.ID)
public class CrackStick {
    public static final String ID = "crack_stick";

    /** Light level of a crack stick: placed, held, dropped or flying. A torch is 14. */
    public static final int LIGHT_LEVEL = 12;

    public CrackStick(IEventBus modBus) {
        ModContent.register(modBus);
    }
}
