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

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.storage.DatabaseExecutor;
import coffee.cobalt.punisher.velocity.command.CobaltPunisherBaseCommand;
import coffee.cobalt.punisher.velocity.litebans.LiteBansImporter;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;

public final class ImportCommand extends CobaltPunisherBaseCommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(ImportCommand.class);

    private final ProxyServer proxy;
    private final LiteBansImporter importer;
    private final ExecutorService executor;

    @Inject
    public ImportCommand(VelocityCommandManager<CommandSource> manager, ConfigStore configs, ProxyServer proxy, LiteBansImporter importer, @DatabaseExecutor ExecutorService executor) {
        super(manager, configs);
        this.proxy = proxy;
        this.importer = importer;
        this.executor = executor;
    }

    @Override
    public void register() {
        manager.command(builder("import").literal("litebans").handler(this::importLiteBans));
    }

    private void importLiteBans(CommandContext<CommandSource> context) {
        if (!proxy.getPluginManager().isLoaded("litebans")) {
            reply(context.sender(), messages().getCommands().getImportNotInstalled());
            return;
        }

        reply(context.sender(), messages().getCommands().getImportStarted());
        executor.execute(() -> {
            try {
                LiteBansImporter.Result result = importer.run();
                reply(context.sender(), messages().getCommands().getImported(),
                        Placeholder.unparsed("punishments", Integer.toString(result.punishments())),
                        Placeholder.unparsed("players", Integer.toString(result.players())),
                        Placeholder.unparsed("skipped", Integer.toString(result.skipped())));
            } catch (Exception | LinkageError exception) {
                LOGGER.error("The import from LiteBans stopped, running it again picks up where it left off", exception);
                reply(context.sender(), messages().getCommands().getFailed());
            }
        });
    }
}
