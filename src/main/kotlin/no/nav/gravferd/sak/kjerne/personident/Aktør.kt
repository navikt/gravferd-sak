package no.nav.gravferd.sak.kjerne.personident

import no.nav.gravferd.sak.kjerne.felles.Entitetsmetadata
import no.nav.gravferd.sak.kjerne.felles.HarEntitetsmetadata

data class Aktør(
    val aktørId: String,
    override val metadata: Entitetsmetadata,
) : HarEntitetsmetadata
