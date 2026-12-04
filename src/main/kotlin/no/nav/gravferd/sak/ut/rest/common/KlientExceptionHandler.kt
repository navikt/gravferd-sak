package no.nav.gravferd.sak.ut.rest.common

import no.nav.familie.felles.klient.KlientException
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.common.feil.ManglerTilgangFeil

fun håndterKlientException(
    exception: KlientException,
    tjeneste: String,
    operasjon: String,
    ikkeFunnetMelding: String,
): Nothing {
    when (exception.httpStatus) {
        403 -> throw ManglerTilgangFeil("Mangler tilgang til $tjeneste")
        404 -> throw IkkeFunnetFeil(ikkeFunnetMelding)
    }

    val httpStatus = exception.httpStatus?.let { ", HTTP $it" }.orEmpty()
    throw Feil("Kunne ikke $operasjon fra $tjeneste$httpStatus.")
}
