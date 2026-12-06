package no.nav.gravferd.sak.ut.rest.oppdrag

import no.nav.familie.oppdragklient.samhandler.SamhandlerHybridKlient
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.web.client.RestClient

class DefaultSamhandlerServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val service = DefaultSamhandlerService(SamhandlerHybridKlient(URL, builder.build(), UTEN_RETRY))

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Test
    fun `henter samhandler med orgnr`() {
        // Arrange
        server
            .expect(requestTo("$BASE_URL/api/tss/orgnr/889640782"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(suksess(SAMHANDLER_JSON))

        // Act
        val samhandler = service.hentSamhandler("889640782")

        // Assert
        assertThat(samhandler.tssEksternId).isEqualTo("80000000001")
        assertThat(samhandler.navn).isEqualTo("Begravelsesbyrå AS")
        assertThat(samhandler.orgNummer).isEqualTo("889640782")
    }

    @Test
    fun `henter samhandler med tssnr`() {
        // Arrange
        server
            .expect(requestTo("$BASE_URL/api/tss/tssnr/80000000001"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(suksess(SAMHANDLER_JSON))

        // Act
        val samhandler = service.hentSamhandlerMedTssNr("80000000001")

        // Assert
        assertThat(samhandler.tssEksternId).isEqualTo("80000000001")
    }

    @Test
    fun `kaster IkkeFunnetFeil når TSS ikke har samhandleren`() {
        // Arrange
        server.expect(requestTo("$BASE_URL/api/tss/orgnr/889640782")).andRespond(feilsvar(404))

        // Act
        val feil = assertThrows(IkkeFunnetFeil::class.java) { service.hentSamhandler("889640782") }

        // Assert
        assertThat(feil.melding).isEqualTo("Fant ikke samhandler i TSS.")
    }

    @Test
    fun `oversetter HTTP 503 til Feil`() {
        // Arrange
        server.expect(requestTo("$BASE_URL/api/tss/tssnr/80000000001")).andRespond(feilsvar(503))

        // Act
        val feil = assertThrows(Feil::class.java) { service.hentSamhandlerMedTssNr("80000000001") }

        // Assert
        verifiserUfarligFeil(feil, "Kunne ikke hente samhandler fra TSS (HTTP, HTTP 503).")
    }

    private companion object {
        const val SAMHANDLER_JSON = """{"tssEksternId":"80000000001","navn":"Begravelsesbyrå AS","adresser":[],"orgNummer":"889640782"}"""
    }
}
