package roguelike.permafrost;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TemperatureController implements Listener {

    public static final int MAX_HEAT = 5; // Will become 10 once overheating gets implemented.
    public static final int MAX_FREEZE = 10;

    public static final int HEAT_THRESHOLD = 5;
    public static final int FREEZE_THRESHOLD = 5;
    public static final int EXTREME_FREEZE_THRESHOLD = 8;

    private static final int BAR_SIZE = 10;

    public static final int INCREASE_FREEZING_SCALAR = 135;
    public static final int DECREASE_FREEZING_SCALAR = 40;

    public static final int MAX_FREEZE_TICKS = 350;

    public static final double NORMAL_FREEZE_DAMAGE = 2.0;
    public static final double EXTREME_FREEZE_EXTRA_DAMAGE = 3.0;

    private final Map<UUID, Integer> temperature = new HashMap<>();

    private final Map<UUID, Boolean> weatherExtraTick = new HashMap<>();

    /**
     * Loop method.
     */
    public void tick(Player player, boolean heating, int heatCap, boolean coldContext, boolean exposedToWeather) {
        UUID id = player.getUniqueId();
        int temp = temperature.getOrDefault(id, 0);

        if (heating) {
            if (temp < heatCap) {
                temp++;
            }
        } else if (coldContext) {
            temp--;
        } else {
            if (temp > 0) temp--;
            else if (temp < 0) temp++;
        }

        temp = Math.max(-MAX_FREEZE, Math.min(MAX_HEAT, temp));

        temperature.put(id, temp);

        applyVanillaFreezing(player, temp);
        renderBar(player, temp);
    }

    /**
     * Stops tracking a desired player's temperature.
     * @param player The desired player.
     */
    public void remove(Player player) {
        temperature.remove(player.getUniqueId());
    }

    /**
     * Gets a desired player's temperature.
     * @param player The desired player.
     * @return Their temperature.
     */
    public int getTemperature(Player player) {
        return temperature.getOrDefault(player.getUniqueId(), 0);
    }

    /**
     * Applies freezing effect to a player if their temperature is low enough.
     * @param player The desired player.
     * @param temp The temperature (presumably of the desired player).
     */
    private void applyVanillaFreezing(Player player, int temp) {

        int currentFreezeTicks = player.getFreezeTicks();

        if (temp <= -FREEZE_THRESHOLD) {

            player.setFreezeTicks(Math.min(MAX_FREEZE_TICKS, currentFreezeTicks + INCREASE_FREEZING_SCALAR));

        } else if (currentFreezeTicks > 0) {
            player.setFreezeTicks(Math.max(0, currentFreezeTicks - DECREASE_FREEZING_SCALAR));
        }

    }

    /**
     * Listener which listens for when players freeze, and increase damage when players are cold enough.
     * @param event An event which damaged a player.
     */
    @EventHandler
    public void onFreezeDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        if (event.getCause() != EntityDamageEvent.DamageCause.FREEZE) return;

        int temp = getTemperature(player);

        if (temp <= -EXTREME_FREEZE_THRESHOLD) {
            event.setDamage(EXTREME_FREEZE_EXTRA_DAMAGE);
        } else {
            event.setDamage(NORMAL_FREEZE_DAMAGE);
        }
    }

    /**
     * Renders a player's temperature bar.
     * @param player The desired player.
     * @param temp The temperature (presumably of the desired player).
     */
    private void renderBar(Player player, int temp) {
        Component bar = Component.text("[");

        if (temp < 0) {
            int freeze = Math.min(-temp, MAX_FREEZE);
            for (int i = 0; i < BAR_SIZE; i++) {
                if (i < freeze) {
                    bar = bar.append(Component.text("█", NamedTextColor.AQUA));
                } else {
                    bar = bar.append(Component.text("░", NamedTextColor.DARK_GRAY));
                }
            }
        } else if (temp > 0) {
            int heat = Math.min(temp, MAX_HEAT);
            for (int i = 0; i < BAR_SIZE; i++) {
                if (i >= BAR_SIZE - heat) {
                    bar = bar.append(Component.text("█", NamedTextColor.GOLD));
                } else {
                    bar = bar.append(Component.text("░", NamedTextColor.DARK_GRAY));
                }
            }
        } else {
            for (int i = 0; i < BAR_SIZE; i++) {
                bar = bar.append(Component.text("░", NamedTextColor.DARK_GRAY));
            }
        }

        bar = bar.append(Component.text("]"));
        player.sendActionBar(bar);
    }
}
