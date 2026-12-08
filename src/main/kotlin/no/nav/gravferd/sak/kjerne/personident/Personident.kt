package no.nav.gravferd.sak.kjerne.personident

import no.nav.gravferd.sak.kjerne.felles.Entitetsmetadata
import no.nav.gravferd.sak.kjerne.felles.HarEntitetsmetadata
import java.time.LocalDateTime

data class Personident(
    val fødselsnummer: String,
    val aktørId: String,
    val aktiv: Boolean,
    val gjelderTil: LocalDateTime?,
    override val metadata: Entitetsmetadata,
) : HarEntitetsmetadata {
    override fun toString(): String = "Personident(aktiv=$aktiv, gjelderTil=$gjelderTil)"
}
