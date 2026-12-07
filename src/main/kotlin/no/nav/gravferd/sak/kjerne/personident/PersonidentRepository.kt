package no.nav.gravferd.sak.kjerne.personident

import java.time.LocalDateTime

interface PersonidentRepository {
    fun opprett(
        fødselsnummer: String,
        aktørId: String,
        aktiv: Boolean,
        gjelderTil: LocalDateTime? = null,
    ): Personident

    fun oppdater(personident: Personident): Personident

    fun hent(fødselsnummer: String): Personident?

    fun hentForAktør(aktørId: String): List<Personident>
}
