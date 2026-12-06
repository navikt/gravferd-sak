package no.nav.gravferd.sak.fake

import no.nav.familie.kontrakter.felles.tss.SamhandlerInfo
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.samhandler.SamhandlerService

class FakeSamhandlerService : SamhandlerService {
    private val samhandlere = ThreadLocal.withInitial { mutableListOf<SamhandlerInfo>() }

    override fun hentSamhandler(orgnr: String): SamhandlerInfo = finn { it.orgNummer == orgnr }

    override fun hentSamhandlerMedTssNr(tssnr: String): SamhandlerInfo = finn { it.tssEksternId == tssnr }

    fun leggTilSamhandler(samhandler: SamhandlerInfo) {
        samhandlere.get().add(samhandler)
    }

    fun nullstill() = samhandlere.remove()

    private fun finn(predikat: (SamhandlerInfo) -> Boolean): SamhandlerInfo =
        samhandlere.get().firstOrNull(predikat) ?: throw IkkeFunnetFeil("Fant ikke samhandler i TSS.")
}
