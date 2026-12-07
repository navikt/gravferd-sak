package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.oppdragklient.SimuleringHybridKlient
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

class DefaultSimuleringServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val service = DefaultSimuleringService(SimuleringHybridKlient(URL, builder.build(), FAGSYSTEM, UTEN_RETRY))

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Test
    fun `poster utbetalingsoppdraget og returnerer resultatet`() {
        // Arrange
        server
            .expect(requestTo("$BASE_URL/api/simulering/v1"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.fagSystem").value(FAGSYSTEM))
            .andRespond(suksess("""{"simuleringMottaker":[]}"""))

        // Act
        val resultat = service.simuler(utbetalingsoppdrag())

        // Assert
        assertThat(resultat.simuleringMottaker).isEmpty()
    }

    @Test
    fun `oversetter HTTP-feil uten personopplysninger`() {
        // Arrange
        server.expect(requestTo("$BASE_URL/api/simulering/v1")).andRespond(feilsvar(500))

        // Act
        val feil = assertThrows(Feil::class.java) { service.simuler(utbetalingsoppdrag()) }

        // Assert
        verifiserUfarligFeil(feil, "Kunne ikke simulere utbetalingsoppdrag (HTTP, HTTP 500).")
    }
}
