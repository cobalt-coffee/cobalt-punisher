package coffee.cobalt.punisher.apitest.bukkit;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.apitest.bukkit.command.PunishmentsCommand;
import coffee.cobalt.punisher.apitest.bukkit.listener.MutedChatAttemptListener;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentIssuedListener;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentRevokedListener;
import org.bukkit.plugin.java.JavaPlugin;

public class CobaltPunisherApiTestBukkit extends JavaPlugin {

    @Override
    public void onEnable() {
        EventBus events = CobaltPunisherApi.get().events();
        events.register(new PunishmentIssuedListener(getSLF4JLogger()));
        events.register(new PunishmentRevokedListener(getSLF4JLogger()));
        events.register(new MutedChatAttemptListener(getSLF4JLogger()));
        registerCommand("punishments", new PunishmentsCommand(getSLF4JLogger()));
    }
}
