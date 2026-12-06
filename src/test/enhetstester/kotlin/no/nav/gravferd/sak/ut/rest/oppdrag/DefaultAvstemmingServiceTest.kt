package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.oppdragklient.AvstemmingMaskinKlient
import no.nav.gravferd.sak.common.feil.Feil
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.web.client.RestClient
import java.time.LocalDateTime
import java.util.UUID

class DefaultAvstemmingServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val service = DefaultAvstemmingService(AvstemmingMaskinKlient(URL, builder.build(), FAGSYSTEM))
    private val tidspunkt = LocalDateTime.of(2026, 1, 1, 0, 0)

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Test
    fun `grensesnittavstemming sender fagsystem og avstemmingId`() {
        // Arrange
        val avstemmingId = UUID.randomUUID()
        server
            .expect(requestTo("$BASE_URL/api/grensesnittavstemming"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.fagsystem").value(FAGSYSTEM))
            .andExpect(jsonPath("$.avstemmingId").value(avstemmingId.toString()))
            .andRespond(suksess("\"OK\""))

        // Act & Assert
        service.grensesnittavstem(tidspunkt, tidspunkt.plusDays(1), avstemmingId)
    }

    @Test
    fun `henter siste utbetalingsoppdrag for fagsaker`() {
        // Arrange
        server
            .expect(requestTo("$BASE_URL/api/ITGS/fagsaker/siste-utbetalingsoppdrag"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(suksess("[]"))

        // Act
        val oppdrag = service.hentSisteUtbetalingsoppdragForFagsaker(setOf("sak-1"))

        // Assert
        assertThat(oppdrag).isEmpty()
    }

    @Test
    fun `oversetter HTTP-feil til Feil`() {
        // Arrange
        val transaksjonsId = UUID.randomUUID()
        server
            .expect(
                requestTo(
                    "$BASE_URL/api/v2/konsistensavstemming?sendStartmelding=true&sendAvsluttmelding=false&transaksjonsId=$transaksjonsId",
                ),
            ).andRespond(feilsvar(500))

        // Act
        val feil = assertThrows(Feil::class.java) { service.konsistensavstemStart(tidspunkt, transaksjonsId) }

        // Assert
        verifiserUfarligFeil(feil, "Kunne ikke starte konsistensavstemming (HTTP, HTTP 500).")
    }
}
