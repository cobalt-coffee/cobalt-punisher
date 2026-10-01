package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;

public final class KickCommand extends PunishmentBaseCommand {

    @Inject
    public KickCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, MessagesConfig messages, TemplatesConfig templates, Logger logger) {
        super(manager, proxy, service, messages, templates, logger);
    }

    @Override
    public void register() {
        manager.command(builder("kick")
                .required("reason", StringParser.greedyStringParser(), reasons(PunishmentType.KICK))
                .handler(context -> punish(context, PunishmentType.KICK)));
    }
}
