package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.CobaltPunisherBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.suggestion.SuggestionProvider;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.stream.Stream;

public final class StatsCommand extends CobaltPunisherBaseCommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(StatsCommand.class);

    private final PunishmentService service;

    @Inject
    public StatsCommand(VelocityCommandManager<CommandSource> manager, ConfigStore configs, PunishmentService service) {
        super(manager, configs);
        this.service = service;
    }

    @Override
    public void register() {
        manager.command(builder("stats")
                .required("type", StringParser.stringParser(), SuggestionProvider.blockingStrings((context, input) ->
                        Stream.concat(Stream.of("BAN", "MUTE", "KICK"), configs.get(TemplatesConfig.class).getTemplates().values().stream().flatMap(template -> template.getTypes().stream()))
                                .map(type -> type.toLowerCase(Locale.ROOT))
                                .distinct()
                                .toList()))
                .handler(this::stats));
    }

    private void stats(CommandContext<CommandSource> context) {
        String input = context.get("type");
        String shown = input.toLowerCase(Locale.ROOT).replace('_', ' ');

        PunishmentType type;
        try {
            type = new PunishmentType(input.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            reply(context.sender(), messages().getCommands().getStatsEmpty(), Placeholder.unparsed("type", shown));
            return;
        }

        service.countByReason(type).thenCombine(service.countActive(type), (reasons, active) -> {
            if (reasons.isEmpty()) {
                reply(context.sender(), messages().getCommands().getStatsEmpty(), Placeholder.unparsed("type", shown));
                return null;
            }

            reply(context.sender(), messages().getCommands().getStatsHeader(),
                    Placeholder.unparsed("type", shown),
                    Placeholder.unparsed("total", Integer.toString(reasons.values().stream().mapToInt(Integer::intValue).sum())),
                    Placeholder.unparsed("active", Integer.toString(active)));

            reasons.forEach((reason, count) -> reply(context.sender(), messages().getCommands().getStatsReason(),
                    Placeholder.unparsed("reason", reason),
                    Placeholder.unparsed("count", Integer.toString(count))));
            return null;
        }).exceptionally(exception -> {
            LOGGER.error("Could not count the {} punishments", type, exception);
            reply(context.sender(), messages().getCommands().getFailed());
            return null;
        });
    }
}
