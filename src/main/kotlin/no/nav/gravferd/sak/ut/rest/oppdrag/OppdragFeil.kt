package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.oppdragklient.OppdragException
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.secureLogger

/** Message og stacktrace kan inneholde personopplysninger, så exceptionen logges bare til secureLogger. */
internal fun OppdragException.tilFeil(handling: String): Feil {
    secureLogger.warn("Kunne ikke $handling", this)
    val httpStatus = httpStatus?.let { ", HTTP $it" }.orEmpty()
    return Feil("Kunne ikke $handling (${feiltype.name}$httpStatus).")
}
