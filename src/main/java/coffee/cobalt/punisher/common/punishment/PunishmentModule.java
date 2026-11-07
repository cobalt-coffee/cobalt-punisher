package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import com.google.inject.AbstractModule;
import com.google.inject.Singleton;

public final class PunishmentModule extends AbstractModule {

    @Override
    protected void configure() {
        bind(PunishmentService.class);
        bind(EventBus.class).in(Singleton.class);
        bind(PunishmentRepository.class).to(JooqPunishmentRepository.class).in(Singleton.class);
    }
}
