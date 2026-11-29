package coffee.cobalt.punisher.velocity.listener;

import coffee.cobalt.punisher.api.event.BannedLoginAttemptEvent;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import com.google.inject.Inject;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class LoginListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginListener.class);

    private final PunishmentService service;
    private final ConfigStore configs;
    private final EventBus events;

    @Subscribe
    public EventTask onLogin(LoginEvent event) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        return EventTask.resumeWhenComplete(service.describeActive(event.getPlayer().getUniqueId(), PunishmentType.BAN).handle((ban, failure) -> {
            if (failure != null) {
                LOGGER.error("Could not check whether {} is banned, refusing the login", event.getPlayer().getUsername(), failure);
                event.setResult(ComponentResult.denied(messages.render(messages.getScreens().getLookupFailed())));
                return null;
            }

            ban.ifPresent(packet -> {
                event.setResult(ComponentResult.denied(messages.render(messages.playerMessage(packet.getPunishment()), messages.placeholders(packet))));
                events.post(new BannedLoginAttemptEvent(packet.getPunishment(), event.getPlayer().getUsername()));
            });
            return null;
        }));
    }
}
