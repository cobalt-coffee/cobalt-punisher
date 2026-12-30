ALTER TABLE cobalt_punisher_punishments ADD COLUMN one_shot BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE cobalt_punisher_punishments SET one_shot = TRUE WHERE type = 'KICK';
