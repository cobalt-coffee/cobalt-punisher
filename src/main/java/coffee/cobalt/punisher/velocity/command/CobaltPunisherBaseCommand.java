package coffee.cobalt.punisher.velocity.command;

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import com.velocitypowered.api.command.CommandSource;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.incendo.cloud.Command;
import org.incendo.cloud.velocity.VelocityCommandManager;

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class CobaltPunisherBaseCommand {

    protected final VelocityCommandManager<CommandSource> manager;
    protected final ConfigStore configs;

    public abstract void register();

    protected Command.Builder<CommandSource> builder(String name) {
        return manager.commandBuilder("cobaltpunisher")
                .literal(name)
                .permission("cobaltpunisher." + name);
    }

    protected MessagesConfig messages() {
        return configs.get(MessagesConfig.class);
    }

    protected void reply(CommandSource sender, String template, TagResolver... placeholders) {
        sender.sendMessage(messages().render(template, placeholders));
    }
}
