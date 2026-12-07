package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.kontrakter.felles.tss.SamhandlerInfo
import no.nav.familie.oppdragklient.OppdragException
import no.nav.familie.oppdragklient.samhandler.SamhandlerHybridKlient
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.samhandler.SamhandlerService
import org.springframework.stereotype.Component

@Component
class DefaultSamhandlerService(
    private val samhandlerHybridKlient: SamhandlerHybridKlient,
) : SamhandlerService {
    override fun hentSamhandler(orgnr: String): SamhandlerInfo = hent { samhandlerHybridKlient.hentSamhandler(orgnr) }

    override fun hentSamhandlerMedTssNr(tssnr: String): SamhandlerInfo = hent { samhandlerHybridKlient.hentSamhandlerMedTssNr(tssnr) }

    private fun hent(kall: () -> SamhandlerInfo): SamhandlerInfo =
        try {
            kall()
        } catch (exception: OppdragException) {
            if (exception.httpStatus == 404) {
                throw IkkeFunnetFeil("Fant ikke samhandler i TSS.")
            }
            throw exception.tilFeil("hente samhandler fra TSS")
        }
}
