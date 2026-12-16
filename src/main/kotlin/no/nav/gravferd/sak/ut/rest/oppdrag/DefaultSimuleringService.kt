package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.felles.klient.KlientException
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag
import no.nav.familie.kontrakter.felles.simulering.DetaljertSimuleringResultat
import no.nav.familie.oppdragklient.SimuleringHybridKlient
import no.nav.gravferd.sak.kjerne.simulering.SimuleringService
import no.nav.gravferd.sak.ut.rest.common.håndterKlientException
import org.springframework.stereotype.Component

@Component
class DefaultSimuleringService(
    private val simuleringHybridKlient: SimuleringHybridKlient,
) : SimuleringService {
    override fun simuler(utbetalingsoppdrag: Utbetalingsoppdrag): DetaljertSimuleringResultat =
        try {
            simuleringHybridKlient.simuler(utbetalingsoppdrag)
        } catch (exception: KlientException) {
            håndterKlientException(
                exception = exception,
                tjeneste = "Oppdrag",
                operasjon = "simulere oppdrag",
            )
        }
}
