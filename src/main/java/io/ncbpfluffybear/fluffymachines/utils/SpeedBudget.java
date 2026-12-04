package io.ncbpfluffybear.fluffymachines.utils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nonnull;
import org.bukkit.Location;

/**
 * How many times an instant machine (one craft per Slimefun tick) may work in this tick at the speed of
 * machine-speed.yml of the Slimefun fork: speed 2 gives 2 crafts per tick, speed 0.5 one craft every other tick.
 * The energy is taken per craft, so the energy of one product stays the same.
 */
public final class SpeedBudget {

    private static final int MAX_PER_TICK = 64;
    private static final Map<Location, Double> CARRY = new ConcurrentHashMap<>();

    private SpeedBudget() {
    }

    /**
     * @return the amount of crafts the machine at the location may do in this tick, 1 at the default speed
     */
    public static int crafts(@Nonnull String speedId, @Nonnull Location location) {
        double speed = SpeedHook.speed(speedId);
        if (speed == 1.0) {
            return 1;
        }

        double total = CARRY.getOrDefault(location, 0.0) + speed;
        int whole = (int) Math.min(MAX_PER_TICK, total);
        CARRY.put(location, Math.min(1.0, total - whole));
        return whole;
    }
}
