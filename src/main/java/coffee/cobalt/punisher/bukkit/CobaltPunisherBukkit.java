package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Stage;
import lombok.Getter;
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

        injector = Guice.createInjector(Stage.PRODUCTION, new BukkitModule(this));
    }

    @Override
    public void onDisable() {
        if (injector == null) return;

        RedisModule.close(injector);
        DatabaseModule.close(injector);
    }
}
