package no.nav.gravferd.sak.kjerne.oppgave

interface OppgaveService {
    fun opprettOppgave(oppgave: OpprettOppgave): Oppgave

    fun hentOppgave(oppgaveId: Long): Oppgave

    fun ferdigstillOppgave(
        oppgaveId: Long,
        versjon: Int,
    ): Oppgave
}
