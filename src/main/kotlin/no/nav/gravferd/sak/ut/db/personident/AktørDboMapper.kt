package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.kjerne.personident.Aktør
import no.nav.gravferd.sak.ut.db.DboMapper

object AktørDboMapper : DboMapper<Aktør, AktørDbo>() {
    override fun lagDboUtenMetadata(aktør: Aktør): AktørDbo = AktørDbo(aktørId = aktør.aktørId)
}
