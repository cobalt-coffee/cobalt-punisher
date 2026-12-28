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
package coffee.cobalt.punisher.api.punishment;

/**
 * What {@link coffee.cobalt.punisher.api.CobaltPunisherApi#punish} did.
 *
 * @param punishment the new punishment if it was issued, otherwise the one already in force
 */
public record PunishResult(Status status, Punishment punishment) {

    public static PunishResult issued(final Punishment punishment) {
        return new PunishResult(Status.ISSUED, punishment);
    }

    public static PunishResult alreadyPunished(final Punishment active) {
        return new PunishResult(Status.ALREADY_PUNISHED, active);
    }

    public enum Status {
        ISSUED,
        /**
         * The target already had a punishment of this type in force, so nothing was stored.
         */
        ALREADY_PUNISHED
    }
}
