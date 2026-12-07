package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.kjerne.personident.Aktør
import no.nav.gravferd.sak.kjerne.personident.AktørRepository
import no.nav.gravferd.sak.ut.db.DboRepository
import org.springframework.data.jdbc.core.JdbcAggregateOperations
import org.springframework.stereotype.Repository

@Repository
class DefaultAktørRepository(
    jdbcAggregateOperations: JdbcAggregateOperations,
) : DboRepository<AktørDbo, String>(jdbcAggregateOperations, AktørDbo::class.java),
    AktørRepository {
    override fun opprett(aktørId: String): Aktør = opprettDbo(AktørDbo(aktørId = aktørId)).tilDomene()

    override fun oppdater(aktør: Aktør): Aktør = oppdaterDbo(AktørDboMapper.tilDbo(aktør)).tilDomene()

    override fun hent(aktørId: String): Aktør? = hentDbo(aktørId)?.tilDomene()

    private fun AktørDbo.tilDomene() =
        Aktør(
            aktørId = aktørId,
            metadata = this.tilMetadata(),
        )
}
