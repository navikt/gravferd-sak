package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.kjerne.personident.Personident
import no.nav.gravferd.sak.ut.db.DboMapper

object PersonidentDboMapper : DboMapper<Personident, PersonidentDbo>() {
    override fun lagDboUtenMetadata(personident: Personident): PersonidentDbo =
        PersonidentDbo(
            fødselsnummer = personident.fødselsnummer,
            aktørId = personident.aktørId,
            aktiv = personident.aktiv,
            gjelderTil = personident.gjelderTil,
        )
}
