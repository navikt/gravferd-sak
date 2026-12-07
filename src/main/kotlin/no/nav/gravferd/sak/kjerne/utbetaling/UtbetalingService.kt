package no.nav.gravferd.sak.kjerne.utbetaling

import no.nav.familie.kontrakter.felles.oppdrag.OppdragId
import no.nav.familie.kontrakter.felles.oppdrag.OppdragStatus
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag

interface UtbetalingService {
    /** Idempotent: returnerer uten feil også når oppdraget allerede er mottatt. */
    fun iverksettOppdrag(utbetalingsoppdrag: Utbetalingsoppdrag)

    /** [OppdragStatus.LAGT_PÅ_KØ] betyr at kvitteringen ikke er mottatt ennå. */
    fun hentStatus(oppdragId: OppdragId): OppdragStatus

    /** Kaster [OppdragAlleredeKvittertFeil] hvis oppdraget allerede er kvittert. */
    fun opprettManuellKvittering(oppdragId: OppdragId): OppdragStatus
}
