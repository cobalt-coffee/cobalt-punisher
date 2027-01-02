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
package coffee.cobalt.punisher.velocity.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import coffee.cobalt.punisher.velocity.listener.PostLoginListener;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VelocityPunishmentHandler implements PunishmentNotificationPacket.Handler {

    private final ProxyServer proxy;
    private final ConfigStore configs;
    private final PunisherConfig config;
    private final Provider<PostLoginListener> postLogin;

    @Override
    public void resync() {
        PostLoginListener listener = postLogin.get();
        for (Player player : proxy.getAllPlayers()) {
            listener.recheck(player);
        }
    }

    @Override
    public void handle(final PunishmentNotificationPacket packet) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        Punishment punishment = packet.getPunishment();
        TagResolver placeholders = messages.placeholders(packet);

        if (!punishment.isRevoked() && (PunishmentType.BAN.equals(punishment.type()) || PunishmentType.KICK.equals(punishment.type()))) {
            Component screen = messages.render(messages.playerMessage(punishment), placeholders);
            long delay = PunishmentType.BAN.equals(punishment.type()) ? config.getBanDisconnectDelayMillis() : 0L;
            CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS).execute(() -> proxy.getPlayer(punishment.target()).ifPresent(player -> player.disconnect(screen)));
        }

        Component notification = messages.render(messages.notification(punishment), placeholders);
        boolean everyone = packet.isBroadcast() && !punishment.isRevoked();

        UUID actor = punishment.isRevoked() ? punishment.revokedBy() : punishment.issuer();

        proxy.getConsoleCommandSource().sendMessage(notification);
        for (Player player : proxy.getAllPlayers()) {
            if (everyone || player.getUniqueId().equals(actor) || player.hasPermission("cobaltpunisher.notify")) {
                player.sendMessage(notification);
            }
        }
    }
}
