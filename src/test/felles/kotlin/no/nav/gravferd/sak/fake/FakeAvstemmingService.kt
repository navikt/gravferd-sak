package no.nav.gravferd.sak.fake

import no.nav.familie.kontrakter.felles.oppdrag.PerioderForBehandling
import no.nav.familie.kontrakter.felles.oppdrag.UtbetalingsoppdragForKonsistensavstemming
import no.nav.gravferd.sak.kjerne.avstemming.AvstemmingService
import java.time.LocalDateTime
import java.util.UUID

class FakeAvstemmingService : AvstemmingService {
    private val utbetalingsoppdrag = ThreadLocal.withInitial { mutableListOf<UtbetalingsoppdragForKonsistensavstemming>() }

    override fun grensesnittavstem(
        fra: LocalDateTime,
        til: LocalDateTime,
        avstemmingId: UUID,
    ) = Unit

    override fun konsistensavstemStart(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    ) = Unit

    override fun konsistensavstemData(
        avstemmingstidspunkt: LocalDateTime,
        perioderForBehandlinger: List<PerioderForBehandling>,
        transaksjonsId: UUID,
    ) = Unit

    override fun konsistensavstemAvslutt(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    ) = Unit

    override fun hentSisteUtbetalingsoppdragForFagsaker(fagsakIder: Set<String>): List<UtbetalingsoppdragForKonsistensavstemming> =
        utbetalingsoppdrag.get().filter { it.fagsakId in fagsakIder }

    fun leggTilUtbetalingsoppdrag(oppdrag: UtbetalingsoppdragForKonsistensavstemming) {
        utbetalingsoppdrag.get().add(oppdrag)
    }

    fun nullstill() = utbetalingsoppdrag.remove()
}
