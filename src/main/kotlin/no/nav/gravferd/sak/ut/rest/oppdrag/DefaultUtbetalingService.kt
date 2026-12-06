package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.kontrakter.felles.oppdrag.OppdragId
import no.nav.familie.kontrakter.felles.oppdrag.OppdragStatus
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag
import no.nav.familie.oppdragklient.OppdragException
import no.nav.familie.oppdragklient.OppdragHybridKlient
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.utbetaling.OppdragAlleredeKvittertFeil
import no.nav.gravferd.sak.kjerne.utbetaling.UtbetalingService
import org.springframework.stereotype.Component

@Component
class DefaultUtbetalingService(
    private val oppdragHybridKlient: OppdragHybridKlient,
) : UtbetalingService {
    override fun iverksettOppdrag(utbetalingsoppdrag: Utbetalingsoppdrag) {
        try {
            oppdragHybridKlient.iverksettOppdrag(utbetalingsoppdrag)
        } catch (exception: OppdragException) {
            // 409 betyr at oppdraget allerede er mottatt, så kallet er idempotent
            if (exception.httpStatus == 409) {
                return
            }
            throw exception.tilFeil("iverksette oppdrag")
        }
    }

    override fun hentStatus(oppdragId: OppdragId): OppdragStatus =
        try {
            oppdragHybridKlient.hentStatus(oppdragId)
        } catch (exception: OppdragException) {
            if (exception.httpStatus == 404) {
                throw IkkeFunnetFeil("Oppdraget finnes ikke.")
            }
            throw exception.tilFeil("hente status for oppdrag")
        }

    override fun opprettManuellKvittering(oppdragId: OppdragId): OppdragStatus =
        try {
            oppdragHybridKlient.opprettManuellKvittering(oppdragId)
        } catch (exception: OppdragException) {
            if (exception.httpStatus == 409) {
                throw OppdragAlleredeKvittertFeil()
            }
            throw exception.tilFeil("opprette manuell kvittering for oppdrag")
        }
}
