package coffee.cobalt.punisher.velocity.listener;

import coffee.cobalt.punisher.common.punishment.PunishmentService;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PostLoginListener {

    private final PunishmentService service;

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        service.recordPlayer(event.getPlayer().getUniqueId(), event.getPlayer().getUsername());
    }
}
