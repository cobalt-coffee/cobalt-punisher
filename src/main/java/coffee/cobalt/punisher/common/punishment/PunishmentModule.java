package coffee.cobalt.punisher.common.punishment;

import com.google.inject.AbstractModule;
import com.google.inject.Singleton;

public final class PunishmentModule extends AbstractModule {

    @Override
    protected void configure() {
        bind(PunishmentService.class);
        bind(PunishmentRepository.class).to(JooqPunishmentRepository.class).in(Singleton.class);
    }
}
