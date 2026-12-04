package no.nav.gravferd.sak.fake

import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.oppgave.Oppgave
import no.nav.gravferd.sak.kjerne.oppgave.OppgaveService
import no.nav.gravferd.sak.kjerne.oppgave.OppgaveVersjonskonfliktFeil
import no.nav.gravferd.sak.kjerne.oppgave.OpprettOppgave
import no.nav.gravferd.sak.kjerne.oppgave.Status
import java.util.concurrent.atomic.AtomicLong

class FakeOppgaveService : OppgaveService {
    private val nesteId = AtomicLong(1)
    private val oppgaver = ThreadLocal.withInitial { mutableMapOf<Long, Oppgave>() }

    override fun opprettOppgave(oppgave: OpprettOppgave): Oppgave {
        val opprettetOppgave =
            Oppgave(
                id = nesteId.getAndIncrement(),
                tildeltEnhetsnr = oppgave.behandlendeEnhet.enhetsnr,
                tema = "GRA",
                oppgavetype = oppgave.oppgavetype.verdi,
                versjon = 1,
                status = Status.OPPRETTET,
                aktivDato = oppgave.aktivDato,
            )
        oppgaver.get()[opprettetOppgave.id] = opprettetOppgave
        return opprettetOppgave
    }

    override fun hentOppgave(oppgaveId: Long): Oppgave = oppgaver.get()[oppgaveId] ?: throw IkkeFunnetFeil("Oppgaven finnes ikke.")

    override fun ferdigstillOppgave(
        oppgaveId: Long,
        versjon: Int,
    ): Oppgave {
        val oppgave = oppgaver.get()[oppgaveId] ?: throw Feil("Oppgave med id $oppgaveId ikke funnet.")
        if (oppgave.versjon != versjon) {
            throw OppgaveVersjonskonfliktFeil()
        }

        val ferdigstiltOppgave = oppgave.copy(status = Status.FERDIGSTILT, versjon = oppgave.versjon + 1)
        oppgaver.get()[oppgaveId] = ferdigstiltOppgave
        return ferdigstiltOppgave
    }

    fun nullstill() = oppgaver.remove()
}
