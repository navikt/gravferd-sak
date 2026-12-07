package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.kjerne.personident.Personident
import no.nav.gravferd.sak.kjerne.personident.PersonidentRepository
import no.nav.gravferd.sak.ut.db.DboRepository
import org.springframework.data.jdbc.core.JdbcAggregateOperations
import org.springframework.data.relational.core.query.Criteria
import org.springframework.data.relational.core.query.Query
import org.springframework.data.relational.core.query.isEqual
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
class DefaultPersonidentRepository(
    jdbcAggregateOperations: JdbcAggregateOperations,
) : DboRepository<PersonidentDbo, String>(jdbcAggregateOperations, PersonidentDbo::class.java),
    PersonidentRepository {
    override fun opprett(
        fødselsnummer: String,
        aktørId: String,
        aktiv: Boolean,
        gjelderTil: LocalDateTime?,
    ): Personident =
        opprettDbo(
            PersonidentDbo(
                fødselsnummer = fødselsnummer,
                aktørId = aktørId,
                aktiv = aktiv,
                gjelderTil = gjelderTil,
            ),
        ).tilDomene()

    override fun oppdater(personident: Personident): Personident = oppdaterDbo(PersonidentDboMapper.tilDbo(personident)).tilDomene()

    override fun hent(fødselsnummer: String): Personident? = hentDbo(fødselsnummer)?.tilDomene()

    override fun hentForAktør(aktørId: String): List<Personident> =
        finnAlleDbo(Query.query(Criteria.where("aktørId") isEqual aktørId))
            .map { it.tilDomene() }

    private fun PersonidentDbo.tilDomene() =
        Personident(
            fødselsnummer = fødselsnummer,
            aktørId = aktørId,
            aktiv = aktiv,
            gjelderTil = gjelderTil,
            metadata = this.tilMetadata(),
        )
}
