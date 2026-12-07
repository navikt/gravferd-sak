package no.nav.gravferd.sak.kjerne.samhandler

import no.nav.familie.kontrakter.felles.tss.SamhandlerInfo

interface SamhandlerService {
    /** Kaster [no.nav.gravferd.sak.common.feil.IkkeFunnetFeil] hvis samhandleren ikke finnes i TSS. */
    fun hentSamhandler(orgnr: String): SamhandlerInfo

    /** Kaster [no.nav.gravferd.sak.common.feil.IkkeFunnetFeil] hvis samhandleren ikke finnes i TSS. */
    fun hentSamhandlerMedTssNr(tssnr: String): SamhandlerInfo
}
