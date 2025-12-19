package roguelike.permafrost;

import org.bukkit.plugin.java.JavaPlugin;

public final class Permafrost extends JavaPlugin {

    private PermafrostManager permafrostManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        permafrostManager = new PermafrostManager(this);
        permafrostManager.start();

    }

    @Override
    public void onDisable() {
        if (permafrostManager != null) {
            permafrostManager.stop();
        }
    }
}
