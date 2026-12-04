package no.nav.gravferd.sak.ut.rest.common

import no.nav.familie.felles.klient.Feiltype
import no.nav.familie.felles.klient.KlientException
import no.nav.gravferd.sak.common.feil.BaseFeil
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.common.feil.ManglerTilgangFeil
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource

class KlientExceptionHandlerTest {
    @Nested
    inner class HåndterKlientException {
        @ParameterizedTest
        @NullSource
        @ValueSource(ints = [403, 404, 400, 401, 409, 500, 502, 503, 504])
        fun `oversetter status uten å bruke interne detaljer`(status: Int?) {
            val (forventetFeiltype, forventetMelding) =
                when (status) {
                    403 -> ManglerTilgangFeil::class.java to "Mangler tilgang til Arkiv"
                    404 -> IkkeFunnetFeil::class.java to "Fant ikke dokumentet i Arkiv"
                    null -> Feil::class.java to "Kunne ikke hente dokument fra Arkiv."
                    else -> Feil::class.java to "Kunne ikke hente dokument fra Arkiv, HTTP $status."
                }
            val feil =
                assertThrows(BaseFeil::class.java) {
                    håndterKlientException(
                        exception = klientException(status),
                        tjeneste = "Arkiv",
                        operasjon = "hente dokument",
                        ikkeFunnetMelding = "Fant ikke dokumentet i Arkiv",
                    )
                }

            assertThat(feil).isExactlyInstanceOf(forventetFeiltype)
            assertThat(feil.melding).isEqualTo(forventetMelding)
        }

        @Test
        fun `utelater melding causekjede og suppressed fra klientfeilen`() {
            val markørMelding = "ORIGINAL_MESSAGE_MARKER"
            val markørCause = "CAUSE_MARKER"
            val markørCauseKjede = "CAUSE_CHAIN_MARKER"
            val markørSuppressed = "SUPPRESSED_MARKER"
            val exception =
                KlientException(
                    Feiltype.HTTP,
                    500,
                    cause = IllegalStateException(markørCause, IllegalArgumentException(markørCauseKjede)),
                    message = markørMelding,
                ).apply {
                    addSuppressed(IllegalArgumentException(markørSuppressed))
                }

            val feil =
                assertThrows(Feil::class.java) {
                    håndterKlientException(
                        exception = exception,
                        tjeneste = "Arkiv",
                        operasjon = "hente dokument",
                        ikkeFunnetMelding = "Fant ikke dokumentet i Arkiv",
                    )
                }
            val feilmeldinger = "${feil.message} ${feil.frontendFeilmelding} ${feil.stackTraceToString()}"

            assertThat(feilmeldinger)
                .doesNotContain(markørMelding, markørCause, markørCauseKjede, markørSuppressed)
            assertThat(feil.cause).isNull()
            assertThat(feil.suppressed).isEmpty()
        }
    }

    private fun klientException(status: Int?) =
        KlientException(
            Feiltype.HTTP,
            status,
            message = "KLIENT_MESSAGE_MARKER",
        )
}
