/*
 * CobaltPunisher - a network-wide ban/mute/kick plugin for Minecraft
 * Copyright (C) 2026  Cobalt Coffee (Mio and Justus)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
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
    private static final int SHOWN_REASONS = 20;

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

            reasons.entrySet().stream().limit(SHOWN_REASONS).forEach(entry -> reply(context.sender(), messages().getCommands().getStatsReason(),
                    Placeholder.unparsed("reason", entry.getKey()),
                    Placeholder.unparsed("count", Integer.toString(entry.getValue()))));
            if (reasons.size() > SHOWN_REASONS) {
                reply(context.sender(), messages().getCommands().getStatsMore(), Placeholder.unparsed("count", Integer.toString(reasons.size() - SHOWN_REASONS)));
            }
            return null;
        }).exceptionally(exception -> {
            LOGGER.error("Could not count the {} punishments", type, exception);
            reply(context.sender(), messages().getCommands().getFailed());
            return null;
        });
    }
}
