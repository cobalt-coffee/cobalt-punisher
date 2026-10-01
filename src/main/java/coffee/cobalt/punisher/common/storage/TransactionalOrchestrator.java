package coffee.cobalt.punisher.common.storage;

import com.google.inject.Inject;
import org.jooq.DSLContext;
import org.jooq.exception.DataAccessException;
import org.jooq.exception.SQLStateClass;
import org.jooq.impl.DSL;

import java.sql.Connection;
import java.util.function.Function;

public class TransactionalOrchestrator {

    // ty justus

    private final DSLContext dsl;

    @Inject
    public TransactionalOrchestrator(DSLContext dsl) {
        this.dsl = dsl;
    }

    // Work that checks for a row and then inserts one only stays correct under SERIALIZABLE: anything weaker lets two
    // transactions both see nothing and both insert. The database aborts one of them instead (a serialization failure
    // on Postgres, a deadlock on MySQL), so the work has to be free of side effects and is simply run again.
    public <T> T orchestrateTransactionally(Function<DSLContext, T> work) {
        for (int attempt = 1; ; attempt++) {
            try {
                return dsl.connectionResult(connection -> {
                    // Set before the transaction starts; Hikari restores the pool's default when the connection is returned.
                    connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
                    return DSL.using(dsl.configuration().derive(connection)).transactionResult(configuration -> work.apply(configuration.dsl()));
                });
            } catch (DataAccessException exception) {
                if (exception.sqlStateClass() != SQLStateClass.C40_TRANSACTION_ROLLBACK || attempt == 5) {
                    throw exception;
                }
            }
        }
    }
}
