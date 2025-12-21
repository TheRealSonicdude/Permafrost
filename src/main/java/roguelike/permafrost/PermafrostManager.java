package roguelike.permafrost;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class PermafrostManager {

    private final JavaPlugin plugin;
    private BukkitTask task;

    private final TemperatureController temperatureController = new TemperatureController();

    public PermafrostManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * On plugin start.
     */
    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::tick,
                20L, // start after 1 second
                20L  // run every 1 second
        );
    }

    /**
     * On plugin stop.
     */
    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            temperatureController.remove(player);
        }
    }

    /**
     * Loop method.
     */
    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isDead() || !player.isOnline()) continue;
            evaluatePlayer(player);
        }
    }

    /**
     * Evaluates a desired player's current situation and applies freezing accordingly.
     * @param player The desired player.
     */
    private void evaluatePlayer(Player player) {
        EnvironmentContext env = getEnvironment(player);

        HeatSource source = getHeatSource(player, env);

        boolean heating = source != HeatSource.NONE;
        boolean coldContext =
                env.isNight()
                        || !env.hasSkyAccess()
                        || env.isColdBiome();

        temperatureController.tick(
                player,
                heating,
                source.cap(),
                coldContext
        );
    }

    /**
     * Grabs the current environment that a player is in.
     * @param player The player.
     * @return The environmental context.
     */
    private EnvironmentContext getEnvironment(Player player) {
        World world = player.getWorld();
        Block block = player.getLocation().getBlock();

        boolean hasSkyAccess = block.getLightFromSky() > 0;

        long time = world.getTime();
        boolean isNight = time >= 13000 || time < 1000;

        Biome biome = block.getBiome();
        boolean isColdBiome =
                biome == Biome.LUSH_CAVES
             || biome == Biome.DRIPSTONE_CAVES
             || biome == Biome.DEEP_DARK;

        return new EnvironmentContext(hasSkyAccess, isNight, isColdBiome);
    }

    /**
     * Applies freezing to a desired player.
     * @param player The desired player.
     */
    private void applyFreezing(Player player) {
        int max = player.getMaxFreezeTicks();
        int current = player.getFreezeTicks();

        // Increase freezing by 1 second per tick
        int next = Math.min(max, current + 20);
        player.setFreezeTicks(next);
    }

    /**
     * Warms a desired player up.
     * @param player The desired player.
     */
    private void thaw(Player player) {
        int current = player.getFreezeTicks();

        if (current <= 0) return;

        // Thaw faster than freezing
        int next = Math.max(0, current - 40);
        player.setFreezeTicks(next);
    }

    private record EnvironmentContext(
            boolean hasSkyAccess,
            boolean isNight,
            boolean isColdBiome
    ) {}

    /**
     * Define heat source types here.
     */
    private enum HeatSource {
        NONE(0),
        SUN(5),
        CAMPFIRE(5),
        FIRE(5),
        LANTERN(3),
        TORCH(2);

        private final int cap;

        HeatSource(int cap) {
            this.cap = cap;
        }

        /**
         * Returns the maximum amount of heat you can gain from a source.
         * @return Maximum amount of heat you can gain from a source.
         */
        public int cap() {
            return cap;
        }
    }

    /**
     * Gets the heat source of a desired player. You can also modify this to add or change what counts as specific heat sources.
     * @param player The desired player.
     * @param env The environment that the desired player is in.
     * @return The heat source of the player.
     */
    private HeatSource getHeatSource(Player player, EnvironmentContext env) {
        Block block = player.getLocation().getBlock();

        if (env.hasSkyAccess() && !env.isNight()) {
            return HeatSource.SUN;
        }

        int radius = 3;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {

                    /// Modify what counts as a desired heart source here.
                    switch (block.getRelative(x, y, z).getType()) {
                        case CAMPFIRE -> { return HeatSource.CAMPFIRE; }
                        case FIRE -> { return HeatSource.FIRE; }
                        case LANTERN -> { return HeatSource.LANTERN; }
                        case TORCH -> { return HeatSource.TORCH; }
                    }
                }
            }
        }

        return HeatSource.NONE;
    }


}
