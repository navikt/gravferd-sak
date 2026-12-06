package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.kontrakter.felles.oppdrag.PerioderForBehandling
import no.nav.familie.kontrakter.felles.oppdrag.UtbetalingsoppdragForKonsistensavstemming
import no.nav.familie.oppdragklient.AvstemmingMaskinKlient
import no.nav.familie.oppdragklient.OppdragException
import no.nav.gravferd.sak.kjerne.avstemming.AvstemmingService
import org.springframework.stereotype.Component
import java.time.LocalDateTime
import java.util.UUID

@Component
class DefaultAvstemmingService(
    private val avstemmingMaskinKlient: AvstemmingMaskinKlient,
) : AvstemmingService {
    override fun grensesnittavstem(
        fra: LocalDateTime,
        til: LocalDateTime,
        avstemmingId: UUID,
    ) = utfør("grensesnittavstemme") { avstemmingMaskinKlient.grensesnittavstem(fra, til, avstemmingId) }

    override fun konsistensavstemStart(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    ) = utfør("starte konsistensavstemming") {
        avstemmingMaskinKlient.konsistensavstemStart(avstemmingstidspunkt, transaksjonsId)
    }

    override fun konsistensavstemData(
        avstemmingstidspunkt: LocalDateTime,
        perioderForBehandlinger: List<PerioderForBehandling>,
        transaksjonsId: UUID,
    ) = utfør("sende data til konsistensavstemming") {
        avstemmingMaskinKlient.konsistensavstemData(avstemmingstidspunkt, perioderForBehandlinger, transaksjonsId)
    }

    override fun konsistensavstemAvslutt(
        avstemmingstidspunkt: LocalDateTime,
        transaksjonsId: UUID,
    ) = utfør("avslutte konsistensavstemming") {
        avstemmingMaskinKlient.konsistensavstemAvslutt(avstemmingstidspunkt, transaksjonsId)
    }

    override fun hentSisteUtbetalingsoppdragForFagsaker(fagsakIder: Set<String>): List<UtbetalingsoppdragForKonsistensavstemming> =
        utfør("hente siste utbetalingsoppdrag for fagsaker") {
            avstemmingMaskinKlient.hentSisteUtbetalingsoppdragForFagsaker(fagsakIder)
        }

    private fun <T> utfør(
        handling: String,
        kall: () -> T,
    ): T =
        try {
            kall()
        } catch (exception: OppdragException) {
            throw exception.tilFeil(handling)
        }
}
