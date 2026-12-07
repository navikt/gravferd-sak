CREATE TABLE aktoer
(
    aktoer_id           VARCHAR PRIMARY KEY,
    versjon             BIGINT       NOT NULL DEFAULT 0,
    opprettet_av        VARCHAR      NOT NULL,
    opprettet_tidspunkt TIMESTAMP(3) NOT NULL,
    endret_av           VARCHAR,
    endret_tidspunkt    TIMESTAMP(3)
);

CREATE TABLE personident
(
    foedselsnummer      VARCHAR PRIMARY KEY,
    fk_aktoer_id        VARCHAR      NOT NULL,
    aktiv               BOOLEAN      NOT NULL,
    gjelder_til         TIMESTAMP(3),
    versjon             BIGINT       NOT NULL DEFAULT 0,
    opprettet_av        VARCHAR      NOT NULL,
    opprettet_tidspunkt TIMESTAMP(3) NOT NULL,
    endret_av           VARCHAR,
    endret_tidspunkt    TIMESTAMP(3),
    CONSTRAINT personident_fk_aktoer_id_fkey FOREIGN KEY (fk_aktoer_id) REFERENCES aktoer (aktoer_id) ON UPDATE CASCADE
);

CREATE INDEX personident_fk_aktoer_id_idx ON personident (fk_aktoer_id);
CREATE UNIQUE INDEX personident_en_aktiv_per_aktoer_idx ON personident (fk_aktoer_id) WHERE aktiv;
