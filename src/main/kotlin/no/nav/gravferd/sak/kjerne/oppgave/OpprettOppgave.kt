package no.nav.gravferd.sak.kjerne.oppgave

import java.time.LocalDate

data class OpprettOppgave(
    val oppgavetype: Oppgavetype,
    val behandlendeEnhet: BehandlendeEnhet,
    val aktivDato: LocalDate = LocalDate.now(),
)
