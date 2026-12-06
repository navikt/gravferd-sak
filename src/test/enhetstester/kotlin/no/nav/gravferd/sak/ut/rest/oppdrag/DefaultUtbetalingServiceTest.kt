package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.kontrakter.felles.oppdrag.OppdragStatus
import no.nav.familie.oppdragklient.OppdragHybridKlient
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.utbetaling.OppdragAlleredeKvittertFeil
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient

class DefaultUtbetalingServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val service = DefaultUtbetalingService(OppdragHybridKlient(URL, builder.build(), FAGSYSTEM, UTEN_RETRY))

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Nested
    inner class IverksettOppdrag {
        @Test
        fun `poster utbetalingsoppdraget`() {
            // Arrange
            server
                .expect(requestTo("$BASE_URL/api/oppdrag"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.fagSystem").value(FAGSYSTEM))
                .andExpect(jsonPath("$.saksnummer").value("sak-1"))
                .andRespond(suksess("\"Oppdrag sendt OK\""))

            // Act & Assert
            service.iverksettOppdrag(utbetalingsoppdrag())
        }

        @Test
        fun `godtar HTTP 409 som suksess fordi oppdraget allerede er mottatt`() {
            // Arrange
            server.expect(requestTo("$BASE_URL/api/oppdrag")).andRespond(feilsvar(409))

            // Act & Assert
            service.iverksettOppdrag(utbetalingsoppdrag())
        }

        @ParameterizedTest
        @ValueSource(ints = [400, 404, 500, 503])
        fun `oversetter andre HTTP-feil uten personopplysninger`(httpStatus: Int) {
            // Arrange
            server.expect(requestTo("$BASE_URL/api/oppdrag")).andRespond(feilsvar(httpStatus))

            // Act
            val feil = assertThrows(Feil::class.java) { service.iverksettOppdrag(utbetalingsoppdrag()) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke iverksette oppdrag (HTTP, HTTP $httpStatus).")
        }

        @Test
        fun `oversetter Ressurs-feil med HTTP 200`() {
            // Arrange
            server
                .expect(requestTo("$BASE_URL/api/oppdrag"))
                .andRespond(
                    withSuccess(
                        """{"data":null,"status":"FEILET","melding":"Feil for $IDENT","frontendFeilmelding":null,"stacktrace":null}""",
                        MediaType.APPLICATION_JSON,
                    ),
                )

            // Act
            val feil = assertThrows(Feil::class.java) { service.iverksettOppdrag(utbetalingsoppdrag()) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke iverksette oppdrag (RESSURS_FEIL).")
        }
    }

    @Nested
    inner class HentStatus {
        @Test
        fun `poster OppdragId og returnerer status`() {
            // Arrange
            server
                .expect(requestTo("$BASE_URL/api/status"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.fagsystem").value(FAGSYSTEM))
                .andExpect(jsonPath("$.personIdent").value(IDENT))
                .andExpect(jsonPath("$.behandlingsId").value("1"))
                .andRespond(suksess("\"KVITTERT_OK\""))

            // Act
            val status = service.hentStatus(oppdragId())

            // Assert
            assertThat(status).isEqualTo(OppdragStatus.KVITTERT_OK)
        }

        @Test
        fun `kaster IkkeFunnetFeil ved HTTP 404`() {
            // Arrange
            server.expect(requestTo("$BASE_URL/api/status")).andRespond(feilsvar(404))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { service.hentStatus(oppdragId()) }

            // Assert
            assertThat(feil.melding).isEqualTo("Oppdraget finnes ikke.")
        }

        @Test
        fun `oversetter HTTP 500 til Feil`() {
            // Arrange
            server.expect(requestTo("$BASE_URL/api/status")).andRespond(feilsvar(500))

            // Act
            val feil = assertThrows(Feil::class.java) { service.hentStatus(oppdragId()) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke hente status for oppdrag (HTTP, HTTP 500).")
        }
    }

    @Nested
    inner class OpprettManuellKvittering {
        @Test
        fun `poster OppdragId og returnerer status`() {
            // Arrange
            server
                .expect(requestTo("$BASE_URL/api/oppdrag/manuell-kvittering"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.behandlingsId").value("1"))
                .andRespond(suksess("\"KVITTERT_OK\""))

            // Act
            val status = service.opprettManuellKvittering(oppdragId())

            // Assert
            assertThat(status).isEqualTo(OppdragStatus.KVITTERT_OK)
        }

        @Test
        fun `kaster OppdragAlleredeKvittertFeil ved HTTP 409`() {
            // Arrange
            server.expect(requestTo("$BASE_URL/api/oppdrag/manuell-kvittering")).andRespond(feilsvar(409))

            // Act & Assert
            assertThrows(OppdragAlleredeKvittertFeil::class.java) { service.opprettManuellKvittering(oppdragId()) }
        }
    }
}
