package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.felles.klient.retry.RetryKlientProperties
import no.nav.familie.kontrakter.felles.oppdrag.OppdragId
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag
import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsperiode
import no.nav.gravferd.sak.common.feil.Feil
import org.assertj.core.api.Assertions.assertThat
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import java.math.BigDecimal
import java.net.URI
import java.time.LocalDate
import java.time.LocalDateTime

internal const val BASE_URL = "https://oppdrag.test"
internal const val FAGSYSTEM = "ITGS"
internal const val IDENT = "12345678910"
internal val URL: URI = URI.create(BASE_URL)
internal val UTEN_RETRY = RetryKlientProperties(enabled = false)

internal fun oppdragId() = OppdragId(fagsystem = FAGSYSTEM, personIdent = IDENT, behandlingsId = "1")

internal fun utbetalingsoppdrag() =
    Utbetalingsoppdrag(
        kodeEndring = Utbetalingsoppdrag.KodeEndring.NY,
        fagSystem = FAGSYSTEM,
        saksnummer = "sak-1",
        aktoer = IDENT,
        saksbehandlerId = "Z999999",
        avstemmingTidspunkt = LocalDateTime.of(2026, 1, 1, 0, 0),
        utbetalingsperiode =
            listOf(
                Utbetalingsperiode(
                    erEndringPåEksisterendePeriode = false,
                    periodeId = 1,
                    datoForVedtak = LocalDate.of(2026, 1, 1),
                    klassifisering = "GRAVFERD",
                    vedtakdatoFom = LocalDate.of(2026, 1, 1),
                    vedtakdatoTom = LocalDate.of(2026, 1, 31),
                    sats = BigDecimal("1000"),
                    satsType = Utbetalingsperiode.SatsType.ENG,
                    utbetalesTil = IDENT,
                    behandlingId = 1,
                ),
            ),
    )

internal fun suksess(data: String) =
    withSuccess(
        """{"data":$data,"status":"SUKSESS","melding":"OK","frontendFeilmelding":null,"stacktrace":null}""",
        MediaType.APPLICATION_JSON,
    )

/** Feilsvar med fødselsnummer i meldingen, slik backenden kan svare. */
internal fun feilsvar(httpStatus: Int) =
    withStatus(HttpStatus.valueOf(httpStatus))
        .contentType(MediaType.APPLICATION_JSON)
        .body("""{"data":null,"status":"FEILET","melding":"Feil for $IDENT","frontendFeilmelding":null,"stacktrace":null}""")

internal fun verifiserUfarligFeil(
    feil: Feil,
    forventetMelding: String,
) {
    assertThat(feil.melding).isEqualTo(forventetMelding).doesNotContain(IDENT)
    assertThat(feil.frontendFeilmelding).isEqualTo("Noe gikk galt. Prøv igjen senere.")
    assertThat(feil.cause).isNull()
}
