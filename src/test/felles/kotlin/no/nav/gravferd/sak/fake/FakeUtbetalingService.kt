package no.nav.gravferd.sak.fake

import no.nav.familie.kontrakter.felles.oppdrag.OppdragId
import no.nav.familie.kontrakter.felles.oppdrag.OppdragStatus
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag
import no.nav.familie.kontrakter.felles.oppdrag.oppdragId
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.utbetaling.OppdragAlleredeKvittertFeil
import no.nav.gravferd.sak.kjerne.utbetaling.UtbetalingService

class FakeUtbetalingService : UtbetalingService {
    private val statuser = ThreadLocal.withInitial { mutableMapOf<OppdragId, OppdragStatus>() }

    override fun iverksettOppdrag(utbetalingsoppdrag: Utbetalingsoppdrag) {
        statuser.get().putIfAbsent(utbetalingsoppdrag.oppdragId, OppdragStatus.LAGT_PÅ_KØ)
    }

    override fun hentStatus(oppdragId: OppdragId): OppdragStatus =
        statuser.get()[oppdragId] ?: throw IkkeFunnetFeil("Oppdraget finnes ikke.")

    override fun opprettManuellKvittering(oppdragId: OppdragId): OppdragStatus {
        if (hentStatus(oppdragId) != OppdragStatus.LAGT_PÅ_KØ) {
            throw OppdragAlleredeKvittertFeil()
        }
        statuser.get()[oppdragId] = OppdragStatus.KVITTERT_OK
        return OppdragStatus.KVITTERT_OK
    }

    fun settStatus(
        oppdragId: OppdragId,
        status: OppdragStatus,
    ) {
        statuser.get()[oppdragId] = status
    }

    fun nullstill() = statuser.remove()
}
