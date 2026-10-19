package coffee.cobalt.punisher.apitest.bukkit;

import coffee.cobalt.punisher.apitest.bukkit.command.PunishmentsCommand;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentIssuedListener;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentRevokedListener;
import org.bukkit.plugin.java.JavaPlugin;

public class CobaltPunisherApiTestBukkit extends JavaPlugin {

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(new PunishmentIssuedListener(getSLF4JLogger()), this);
        getServer().getPluginManager().registerEvents(new PunishmentRevokedListener(getSLF4JLogger()), this);
        registerCommand("punishments", new PunishmentsCommand(getSLF4JLogger()));
    }
}
