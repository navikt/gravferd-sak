package no.nav.gravferd.sak.kjerne.oppgave

import java.time.LocalDate
import java.util.UUID

data class OpprettOppgave(
    val id: UUID,
    val oppgavetype: Oppgavetype,
    val behandlendeEnhet: BehandlendeEnhet,
    val aktivDato: LocalDate,
)
