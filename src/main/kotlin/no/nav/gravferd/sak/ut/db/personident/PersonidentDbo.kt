package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.ut.db.BaseEntitet
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.time.LocalDateTime

@Table("personident")
class PersonidentDbo(
    @Id
    @Column("foedselsnummer")
    var fødselsnummer: String,
    @Column("fk_aktoer_id")
    val aktørId: String,
    val aktiv: Boolean,
    @Column("gjelder_til")
    val gjelderTil: LocalDateTime? = null,
) : BaseEntitet()
