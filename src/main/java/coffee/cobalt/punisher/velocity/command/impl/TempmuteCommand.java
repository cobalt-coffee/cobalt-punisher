package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import org.incendo.cloud.parser.standard.DurationParser;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;

public final class TempmuteCommand extends PunishmentBaseCommand {

    @Inject
    public TempmuteCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, MessagesConfig messages, Logger logger) {
        super(manager, proxy, service, messages, logger);
    }

    @Override
    public void register() {
        manager.command(builder("tempmute")
                .required("duration", DurationParser.durationParser())
                .optional("reason", StringParser.greedyStringParser())
                .handler(context -> punish(context, PunishmentType.MUTE, context.get("duration"))));
    }
}
