package no.nav.gravferd.sak.kjerne.avstemming

import no.nav.familie.kontrakter.felles.oppdrag.PerioderForBehandling
import no.nav.familie.kontrakter.felles.oppdrag.UtbetalingsoppdragForKonsistensavstemming
import java.time.LocalDateTime
import java.util.UUID

interface AvstemmingService {
    fun grensesnittavstem(
        fra: LocalDateTime,
        til: LocalDateTime,
        avstemmingId: UUID,
    )

    fun konsistensavstemStart(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    )

    fun konsistensavstemData(
        avstemmingstidspunkt: LocalDateTime,
        perioderForBehandlinger: List<PerioderForBehandling>,
        transaksjonsId: UUID,
    )

    fun konsistensavstemAvslutt(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    )

    fun hentSisteUtbetalingsoppdragForFagsaker(fagsakIder: Set<String>): List<UtbetalingsoppdragForKonsistensavstemming>
}
