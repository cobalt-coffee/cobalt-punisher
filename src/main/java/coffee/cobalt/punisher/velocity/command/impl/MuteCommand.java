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

public final class MuteCommand extends PunishmentBaseCommand {

    @Inject
    public MuteCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, MessagesConfig messages, TemplatesConfig templates) {
        super(manager, proxy, service, messages, templates);
    }

    @Override
    public void register() {
        manager.command(builder("mute")
                .required("reason", StringParser.greedyStringParser(), reasons(PunishmentType.MUTE))
                .handler(context -> punish(context, PunishmentType.MUTE)));
    }
}
