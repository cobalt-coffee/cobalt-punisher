package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import org.incendo.cloud.velocity.VelocityCommandManager;

public final class UnbanCommand extends PunishmentBaseCommand {

    @Inject
    public UnbanCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, ConfigStore configs) {
        super(manager, proxy, service, configs);
    }

    @Override
    public void register() {
        manager.command(builder("unban")
                .handler(context -> revoke(context, PunishmentType.BAN)));
    }
}
