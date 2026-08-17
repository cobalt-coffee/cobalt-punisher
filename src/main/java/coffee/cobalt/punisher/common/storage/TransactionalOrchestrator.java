package coffee.cobalt.punisher.common.storage;

import com.google.inject.Inject;
import org.jooq.DSLContext;

import java.util.function.Function;

public class TransactionalOrchestrator {

    // ty justus

    private final DSLContext dsl;

    @Inject
    public TransactionalOrchestrator(DSLContext dsl) {
        this.dsl = dsl;
    }

    public <T> T orchestrateTransactionally(Function<DSLContext, T> work) {
        return dsl.transactionResult(configuration -> work.apply(configuration.dsl()));
    }
}
