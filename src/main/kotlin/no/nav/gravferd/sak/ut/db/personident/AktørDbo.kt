package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.ut.db.BaseEntitet
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table

@Table("aktoer")
class AktørDbo(
    @Id
    @Column("aktoer_id")
    var aktørId: String,
) : BaseEntitet()
