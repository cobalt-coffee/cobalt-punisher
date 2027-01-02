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
package coffee.cobalt.punisher.common.config.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import coffee.cobalt.punisher.common.util.TimeUtil;
import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import de.exlll.configlib.PostProcess;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class MessagesConfig {

    @Comment({
            "Every message is written in MiniMessage: https://docs.advntr.dev/minimessage/format.html",
            "",
            "Messages about a punishment understand these placeholders:",
            "  <player>     the punished player",
            "  <issuer>     who issued or lifted it, or the console name below",
            "  <reason>     the reason it was issued with",
            "  <type>       ban, mute or kick, or a type added by another plugin, where VOICE_MUTE reads voice mute",
            "  <duration>   how long it was issued for, or the permanent word below",
            "  <remaining>  how much of that is left, or the permanent word below",
            "  <expires>    the date it runs out, or the never word below",
            "  <date>       the date it was issued",
            "  <server>     the server it was issued on",
            "  <id>         its id",
            "",
            "How the console is named where a player name would go."
    })
    private String consoleName = "Console";

    @Comment({"", "What <duration> and <remaining> say for a permanent punishment, and <expires> for one that never runs out."})
    private String permanent = "permanent";
    private String never = "never";

    @Comment({"", "How <expires> and <date> are written, see java.time.format.DateTimeFormatter."})
    private String dateFormat = "yyyy-MM-dd HH:mm";

    @Comment({"", "What the punished player gets to see: the disconnect screen for bans and kicks, a chat reply for mutes."})
    private Screens screens = new Screens();

    @Comment({
            "",
            "Sent by the proxy to everyone when the issuing server broadcasts punishments,",
            "otherwise only to players with the cobaltpunisher.notify permission. Lifted punishments only ever go to staff."
    })
    private Notifications notifications = new Notifications();

    @Comment({"", "Replies to whoever ran a command. Success needs none: the notification above reaches them too."})
    private Commands commands = new Commands();

    @Getter
    @Configuration
    @SuppressWarnings("FieldMayBeFinal")
    public static class Screens {

        private String ban = "<red>You are permanently banned from this network.</red>\n\n<gray>Reason: <white><reason></white>\n<gray>Ban ID: <white><id></white>";
        private String tempban = "<red>You are banned from this network for another <remaining>.</red>\n\n<gray>Reason: <white><reason></white>\n<gray>Expires: <white><expires></white>\n<gray>Ban ID: <white><id></white>";
        private String kick = "<red>You have been kicked from this network.</red>\n\n<gray>Reason: <white><reason></white>";
        private String mute = "<red>You are permanently muted.</red> <gray>Reason: <white><reason></white>";
        private String tempmute = "<red>You are muted for another <remaining>.</red> <gray>Reason: <white><reason></white>";

        @Comment({"", "Shown when the proxy cannot reach the database to check for a ban; the login is refused rather than let through unchecked."})
        private String lookupFailed = "<red>Your punishments could not be checked right now.</red>\n\n<gray>Please try again in a moment.";
    }

    @Getter
    @Configuration
    @SuppressWarnings("FieldMayBeFinal")
    public static class Notifications {

        private String ban = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was permanently banned by <white><issuer></white>: <white><reason>";
        private String tempban = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was banned for <white><duration></white> by <white><issuer></white>: <white><reason>";
        private String mute = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was permanently muted by <white><issuer></white>: <white><reason>";
        private String tempmute = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was muted for <white><duration></white> by <white><issuer></white>: <white><reason>";
        private String kick = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was kicked by <white><issuer></white>: <white><reason>";
        private String unban = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was unbanned by <white><issuer></white>";
        private String unmute = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>was unmuted by <white><issuer></white>";

        @Comment({"", "These four cover types added by other plugins, oneshotcustom the ones that happen once, like a kick."})
        private String custom = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>received a permanent <type> from <white><issuer></white>: <white><reason>";
        private String tempcustom = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>received a <white><duration></white> <type> from <white><issuer></white>: <white><reason>";
        private String oneshotcustom = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white> <gray>received a <type> from <white><issuer></white>: <white><reason>";
        private String uncustom = "<dark_gray>[<red>Punisher</red>]</dark_gray> <white><player></white><gray>'s <type> was lifted by <white><issuer></white>";
    }

    @Getter
    @Configuration
    @SuppressWarnings("FieldMayBeFinal")
    public static class Commands {

        @Comment("<name> is what was typed.")
        private String playerNotFound = "<red>No player named <white><name></white> has ever joined the network.";
        private String notOnline = "<red><white><name></white> is not online, only online players can be kicked.";

        @Comment({"", "<reason> is what was typed, <reasons> lists the templates.yml reasons this command accepts."})
        private String unknownReason = "<red>You cannot <type> for <white><reason></white><red>. Pick one of: <white><reasons>";
        private String alreadyPunished = "<red><player> already has an active <type> by <issuer> <dark_gray>(<remaining>)</dark_gray><red>: <reason>";
        private String notActive = "<red><player> has no active <type>.";
        private String failed = "<red>Something went wrong, the console knows more.";
        private String cancelled = "<red>Another plugin stopped this.";

        @Comment({"", "The history command shows ten entries per page; <status> is one of the three status lines below.",
                "historyOneShot is for types added by other plugins that happen once, like a kick."})
        private String historyEmpty = "<gray><player> has a clean record.";
        private String historyHeader = "<gray>Punishments of <white><player></white> <dark_gray>(page <page> of <pages>)";
        private String historyEntry = "<dark_gray>[<date>]</dark_gray> <status> <white><type></white> <gray>by <white><issuer></white> <dark_gray>(<duration>)</dark_gray><gray>: <reason>";
        private String historyKick = "<dark_gray>[<date>]</dark_gray> <white>kick</white> <gray>by <white><issuer></white>: <reason>";
        private String historyOneShot = "<dark_gray>[<date>]</dark_gray> <white><type></white> <gray>by <white><issuer></white>: <reason>";
        private String statusActive = "<green>active</green>";
        private String statusExpired = "<gray>expired</gray>";
        private String statusLifted = "<gray>lifted</gray>";

        @Comment({"", "The checkpunishment command lists every punishment currently in force, one entry line each."})
        private String checkNone = "<gray><player> is not punished right now.";
        private String checkHeader = "<gray>Active punishments of <white><player></white>:";
        private String checkEntry = "<red><type></red> <gray>by <white><issuer></white> on <server>, <dark_gray>[<date>]</dark_gray> <gray>expires <white><expires></white> <dark_gray>(<remaining> left, #<id>)</dark_gray><gray>: <white><reason>";

        @Comment({"", "The stats command counts every punishment of a type ever issued, lifted and expired ones included, with one reason line for each of the 20 most common reasons."})
        private String statsEmpty = "<gray>No <type> has been issued yet.";
        private String statsHeader = "<gray>Stats for <white><type></white>: <white><total></white> issued, <white><active></white> active right now";
        private String statsReason = "<dark_gray>-</dark_gray> <white><reason></white><gray>: <white><count>";
        private String statsMore = "<gray>and <white><count></white> less common reasons";

        @Comment({"", "The reload command re-reads messages.yml and templates.yml on every server."})
        private String reloaded = "<green>Messages and templates reloaded.";
        private String reloadFailed = "<red>Could not reload, the old messages and templates stay in use. The console knows more.";

        @Comment({"", "The import command copies the punishments and player names of LiteBans, which has to be installed on the proxy while it runs."})
        private String importNotInstalled = "<red>LiteBans has to be installed on this proxy and connected to its database, it can be removed after the import.";
        private String importStarted = "<gray>Importing from LiteBans, this can take a while...";
        private String imported = "<green>Imported <white><punishments></white> punishments and <white><players></white> players, skipped <white><skipped></white> punishments. <gray>The console lists what was skipped. Now remove LiteBans everywhere and restart the network.";
    }

    public Component render(final String template, final TagResolver... placeholders) {
        return MiniMessage.miniMessage().deserialize(template, placeholders);
    }

    public TagResolver placeholders(final PunishmentNotificationPacket packet) {
        return placeholders(packet.getPunishment(), packet.getTargetName(), packet.getIssuerName());
    }

    public TagResolver placeholders(final Punishment punishment, final String targetName, @Nullable final String issuerName) {
        DateTimeFormatter dates = DateTimeFormatter.ofPattern(dateFormat).withZone(ZoneId.systemDefault());
        Instant expiresAt = punishment.expiresAt();

        return TagResolver.resolver(
                Placeholder.unparsed("player", targetName),
                Placeholder.unparsed("issuer", issuerName == null ? consoleName : issuerName),
                Placeholder.unparsed("reason", punishment.reason()),
                Placeholder.unparsed("type", punishment.type().name().toLowerCase(Locale.ROOT).replace('_', ' ')),
                Placeholder.unparsed("duration", expiresAt == null ? permanent : TimeUtil.format(Duration.between(punishment.issuedAt(), expiresAt))),
                Placeholder.unparsed("remaining", expiresAt == null ? permanent : TimeUtil.format(Duration.between(Instant.now(), expiresAt))),
                Placeholder.unparsed("expires", expiresAt == null ? never : dates.format(expiresAt)),
                Placeholder.unparsed("date", dates.format(punishment.issuedAt())),
                Placeholder.unparsed("server", punishment.server()),
                Placeholder.unparsed("id", Long.toString(punishment.id()))
        );
    }

    public String playerMessage(final Punishment punishment) {
        return switch (punishment.type().name()) {
            case "BAN" -> punishment.isPermanent() ? screens.ban : screens.tempban;
            case "MUTE" -> punishment.isPermanent() ? screens.mute : screens.tempmute;
            case "KICK" -> screens.kick;
            default -> throw new IllegalArgumentException("No screen for punishment type " + punishment.type());
        };
    }

    public String notification(final Punishment punishment) {
        if (punishment.isRevoked()) {
            return switch (punishment.type().name()) {
                case "BAN" -> notifications.unban;
                case "MUTE" -> notifications.unmute;
                default -> notifications.uncustom;
            };
        }

        return switch (punishment.type().name()) {
            case "BAN" -> punishment.isPermanent() ? notifications.ban : notifications.tempban;
            case "MUTE" -> punishment.isPermanent() ? notifications.mute : notifications.tempmute;
            case "KICK" -> notifications.kick;
            default -> {
                if (punishment.type().oneShot()) yield notifications.oneshotcustom;
                yield punishment.isPermanent() ? notifications.custom : notifications.tempcustom;
            }
        };
    }

    @PostProcess
    private void validate() {
        try {
            DateTimeFormatter.ofPattern(dateFormat).withZone(ZoneId.systemDefault()).format(Instant.now());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("messages.yml: dateFormat: " + exception.getMessage());
        }

        validateMessages("screens", screens);
        validateMessages("notifications", notifications);
        validateMessages("commands", commands);
    }

    private static void validateMessages(final String section, final Object messages) {
        for (Field field : messages.getClass().getDeclaredFields()) {
            try {
                MiniMessage.miniMessage().deserialize((String) field.get(messages));
            } catch (ParsingException | IllegalAccessException exception) {
                throw new IllegalArgumentException("messages.yml: " + section + "." + field.getName() + ": " + exception.getMessage());
            }
        }
    }
}
