package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.bukkit.listener.AsyncChatListener;
import coffee.cobalt.punisher.bukkit.listener.AsyncPlayerPreLoginListener;
import coffee.cobalt.punisher.bukkit.listener.PlayerQuitListener;
import coffee.cobalt.punisher.bukkit.listener.PluginDisableListener;
import coffee.cobalt.punisher.bukkit.punishment.BukkitPunishmentHandler;
import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.Injector;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import xyz.xenondevs.invui.InvUI;

@Getter
public class CobaltPunisherBukkit extends JavaPlugin {

    @Getter
    private static CobaltPunisherBukkit instance;

    private Injector injector;

    @Override
    public void onEnable() {
        instance = this;
        InvUI.getInstance().setPlugin(instance);

        injector = CobaltModule.createInjector(new BukkitModule(instance));
        if (injector == null) {
            getServer().getPluginManager().disablePlugin(instance);
            return;
        }

        CobaltPunisherApi.register(injector.getInstance(PunishmentService.class));

        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(AsyncPlayerPreLoginListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(PlayerQuitListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(AsyncChatListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(PluginDisableListener.class), instance);

        // Whoever is already online when the plugin comes up never went through the login listener.
        injector.getInstance(BukkitPunishmentHandler.class).resync();
    }

    @Override
    public void onDisable() {
        if (injector == null) return;

        CobaltPunisherApi.unregister();
        RedisModule.close(injector);
        DatabaseModule.close(injector);
    }
}
