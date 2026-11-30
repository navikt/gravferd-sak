package no.nav.gravferd.sak.ut.rest.oppgave

import no.nav.familie.oppgave.OppgaveException
import no.nav.familie.oppgave.OppgaveHybridKlient
import no.nav.familie.oppgave.modell.Oppgavestatus
import no.nav.familie.oppgave.modell.OpprettOppgaveRequest
import no.nav.familie.oppgave.modell.PatchFelt
import no.nav.familie.oppgave.modell.PatchOppgaveRequest
import no.nav.familie.oppgave.modell.Prioritet
import no.nav.gravferd.sak.kjerne.feil.Feil
import no.nav.gravferd.sak.kjerne.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.oppgave.Oppgave
import no.nav.gravferd.sak.kjerne.oppgave.OppgaveService
import no.nav.gravferd.sak.kjerne.oppgave.OppgaveVersjonskonfliktFeil
import no.nav.gravferd.sak.kjerne.oppgave.OpprettOppgave
import no.nav.gravferd.sak.kjerne.oppgave.Status
import org.springframework.core.retry.RetryTemplate
import org.springframework.stereotype.Component
import java.util.function.Supplier
import no.nav.familie.oppgave.modell.Oppgave as OppgaveDto

@Component
class DefaultOppgaveService(
    private val oppgaveHybridKlient: OppgaveHybridKlient,
) : OppgaveService {
    private val oppgaveRetryTemplate = RetryTemplate(oppgaveRetryPolicy)

    override fun opprettOppgave(oppgave: OpprettOppgave): Oppgave {
        val opprettetOppgave =
            try {
                oppgaveRetryTemplate.invoke(
                    Supplier {
                        oppgaveHybridKlient.opprettOppgave(
                            OpprettOppgaveRequest(
                                uuid = oppgave.id,
                                saksreferanse = oppgave.fagsakId.toString(),
                                aktivDato = oppgave.aktivDato,
                                oppgavetype = oppgave.oppgavetype.verdi,
                                tildeltEnhetsnr = oppgave.behandlendeEnhet.enhetsnr,
                                prioritet = Prioritet.NORM,
                                tema = "GRA",
                                behandlesAvApplikasjon = "gravferd-sak",
                            ),
                        )
                    },
                )
            } catch (exception: OppgaveException) {
                throw operasjonsFeil("opprette", exception)
            }

        return opprettetOppgave.tilDomene()
    }

    override fun hentOppgave(oppgaveId: Long): Oppgave {
        val oppgave =
            try {
                oppgaveRetryTemplate.invoke(Supplier { oppgaveHybridKlient.hentOppgave(oppgaveId) })
            } catch (exception: OppgaveException) {
                if (exception.httpStatus == 404) {
                    throw IkkeFunnetFeil("Oppgaven finnes ikke.")
                }
                throw operasjonsFeil("hente", exception)
            }

        return oppgave.tilDomene()
    }

    override fun ferdigstillOppgave(
        oppgaveId: Long,
        versjon: Int,
    ): Oppgave {
        val oppdatertOppgave =
            try {
                oppgaveRetryTemplate.invoke(
                    Supplier {
                        oppgaveHybridKlient.patchOppgave(
                            oppgaveId,
                            PatchOppgaveRequest(
                                versjon = versjon,
                                status = PatchFelt.Verdi(Oppgavestatus.FERDIGSTILT),
                            ),
                        )
                    },
                )
            } catch (exception: OppgaveException) {
                if (exception.httpStatus == 409) {
                    throw OppgaveVersjonskonfliktFeil()
                }
                throw operasjonsFeil("ferdigstille", exception)
            }

        return oppdatertOppgave.tilDomene()
    }

    private fun operasjonsFeil(
        operasjon: String,
        exception: OppgaveException,
    ): Feil {
        val httpStatus = exception.httpStatus?.let { ", HTTP $it" }.orEmpty()
        return Feil("Kunne ikke $operasjon oppgave (${exception.feiltype.name}$httpStatus).")
    }

    private fun OppgaveDto.tilDomene() =
        Oppgave(
            id = id,
            tildeltEnhetsnr = tildeltEnhetsnr,
            tema = tema,
            oppgavetype = oppgavetype,
            versjon = versjon,
            status = Status.valueOf(status.name),
            aktivDato = aktivDato,
        )
}
