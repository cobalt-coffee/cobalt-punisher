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
    public TransactionalOrchestrator(final DSLContext dsl) {
        this.dsl = dsl;
    }

    // Work that checks for a row and then inserts one only stays correct under SERIALIZABLE: anything weaker lets two
    // transactions both see nothing and both insert. The database aborts one of them instead (a serialization failure
    // on Postgres, a deadlock on MySQL), so the work has to be free of side effects and is simply run again.
    public <T> T orchestrateTransactionally(final Function<DSLContext, T> work) {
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
