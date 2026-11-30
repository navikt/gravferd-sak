package no.nav.gravferd.sak.ut.rest.oppgave

import no.nav.familie.oppgave.OppgaveHybridKlient
import no.nav.gravferd.sak.kjerne.feil.Feil
import no.nav.gravferd.sak.kjerne.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.oppgave.BehandlendeEnhet
import no.nav.gravferd.sak.kjerne.oppgave.Oppgave
import no.nav.gravferd.sak.kjerne.oppgave.OppgaveVersjonskonfliktFeil
import no.nav.gravferd.sak.kjerne.oppgave.Oppgavetype
import no.nav.gravferd.sak.kjerne.oppgave.Status
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.http.client.MockClientHttpRequest
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.client.ExpectedCount
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withException
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.net.URI
import java.time.LocalDate
import java.util.UUID
import no.nav.gravferd.sak.kjerne.oppgave.OpprettOppgave as OpprettOppgaveData

class DefaultOppgaveServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val service = DefaultOppgaveService(OppgaveHybridKlient(URI.create("https://oppgave.test/"), builder.build()))
    private val aktivDato = LocalDate.of(2026, 11, 27)
    private val oppgaveId = 42L
    private val fagsakId = 123L
    private val versjon = 7
    private val oppgaveUrl = "https://oppgave.test/api/v1/oppgaver/$oppgaveId"

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Nested
    inner class OpprettOppgave {
        @Test
        fun `sender opprettingsfeltene og mapper svaret`() {
            // Arrange
            val id = UUID.randomUUID()
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.aktivDato").value("2026-11-27"))
                .andExpect(jsonPath("$.oppgavetype").value("BEH_SAK"))
                .andExpect(jsonPath("$.tildeltEnhetsnr").value("4812"))
                .andExpect(jsonPath("$.prioritet").value("NORM"))
                .andExpect(jsonPath("$.tema").value("GRA"))
                .andExpect(jsonPath("$.saksreferanse").value(fagsakId.toString()))
                .andExpect(jsonPath("$.behandlesAvApplikasjon").value("gravferd-sak"))
                .andExpect { request ->
                    val body = JsonMapper.builder().build().readTree((request as MockClientHttpRequest).bodyAsString)
                    assertThat(body.get("uuid").asString()).isEqualTo(id.toString())
                }.andRespond(withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON))

            // Act
            val oppgave = service.opprettOppgave(opprettingsdata(id))

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave())
        }

        @ParameterizedTest
        @EnumSource(Oppgavetype::class)
        fun `sender koden til valgt oppgavetype`(oppgavetype: Oppgavetype) {
            // Arrange
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andExpect(jsonPath("$.oppgavetype").value(oppgavetype.verdi))
                .andRespond(withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON))

            // Act
            service.opprettOppgave(opprettingsdata(UUID.randomUUID(), oppgavetype = oppgavetype))

            // Assert
            server.verify()
        }

        @ParameterizedTest
        @ValueSource(longs = [123L, 9_876_543_210L])
        fun `sender fagsakens id som saksreferanse i tekstformat`(fagsakId: Long) {
            // Arrange
            val opprettOppgave = opprettingsdata(UUID.randomUUID(), fagsakId = fagsakId)
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andExpect(jsonPath("$.saksreferanse").value(fagsakId.toString()))
                .andExpect(jsonPath("$.behandlesAvApplikasjon").value("gravferd-sak"))
                .andRespond(withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON))

            // Act
            service.opprettOppgave(opprettOppgave)

            // Assert
            server.verify()
        }

        @ParameterizedTest
        @EnumSource(BehandlendeEnhet::class)
        fun `sender nummeret til valgt behandlende enhet`(enhet: BehandlendeEnhet) {
            // Arrange
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andExpect(jsonPath("$.tildeltEnhetsnr").value(enhet.enhetsnr))
                .andRespond(withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON))

            // Act
            service.opprettOppgave(opprettingsdata(UUID.randomUUID(), enhet = enhet))

            // Assert
            server.verify()
        }

        @ParameterizedTest
        @ValueSource(ints = [400, 404, 409, 500, 503])
        fun `oversetter HTTP-feil uten å videreføre responsinnhold`(httpStatus: Int) {
            // Arrange
            server
                .expect(ExpectedCount.times(if (httpStatus in 500..599) 3 else 1), requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andRespond(withStatus(HttpStatus.valueOf(httpStatus)).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))

            // Act
            val feil = assertThrows(Feil::class.java) { service.opprettOppgave(opprettingsdata(UUID.randomUUID())) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke opprette oppgave (HTTP, HTTP $httpStatus).")
        }

        @Test
        fun `oversetter transportfeil uten HTTP-status`() {
            // Arrange
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andRespond(withException(IOException("intern-feildetalj")))

            // Act
            val feil = assertThrows(Feil::class.java) { service.opprettOppgave(opprettingsdata(UUID.randomUUID())) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke opprette oppgave (TRANSPORT).")
        }

        @Test
        fun `oversetter ugyldig svar til feil`() {
            // Arrange
            server
                .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                .andRespond(withSuccess("ikke-json", MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(Feil::class.java) { service.opprettOppgave(opprettingsdata(UUID.randomUUID())) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke opprette oppgave (UGYLDIG_RESPONS).")
        }

        @Test
        fun `prøver på nytt etter midlertidig serverfeil med samme UUID`() {
            // Arrange
            val id = UUID.randomUUID()
            repeat(2) { forsøk ->
                server
                    .expect(requestTo("https://oppgave.test/api/v1/oppgaver"))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(jsonPath("$.uuid").value(id.toString()))
                    .andExpect(jsonPath("$.saksreferanse").value(fagsakId.toString()))
                    .andExpect(jsonPath("$.behandlesAvApplikasjon").value("gravferd-sak"))
                    .andRespond(
                        if (forsøk == 0) {
                            withStatus(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_JSON).body(feilsvar())
                        } else {
                            withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON)
                        },
                    )
            }

            // Act
            val oppgave = service.opprettOppgave(opprettingsdata(id))

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave())
        }
    }

    @Nested
    inner class HentOppgave {
        @ParameterizedTest
        @EnumSource(Status::class)
        fun `henter riktig id og mapper alle felter og statuser`(status: Status) {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(oppgavesvar(status = status), MediaType.APPLICATION_JSON))

            // Act
            val oppgave = service.hentOppgave(oppgaveId)

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave(status = status))
        }

        @Test
        fun `bevarer tema og oppgavetype utenfor eget kodeutvalg`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andRespond(withSuccess(oppgavesvar(tema = "ANNET_TEMA", oppgavetype = "ANNEN_TYPE"), MediaType.APPLICATION_JSON))

            // Act
            val oppgave = service.hentOppgave(oppgaveId)

            // Assert
            assertThat(oppgave.tema).isEqualTo("ANNET_TEMA")
            assertThat(oppgave.oppgavetype).isEqualTo("ANNEN_TYPE")
        }

        @Test
        fun `prøver på nytt etter midlertidig serverfeil og mapper svaret`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))
            server
                .expect(requestTo(oppgaveUrl))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(oppgavesvar(), MediaType.APPLICATION_JSON))

            // Act
            val oppgave = service.hentOppgave(oppgaveId)

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave())
        }

        @Test
        fun `kaster IkkeFunnetFeil ved manglende oppgave`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { service.hentOppgave(oppgaveId) }

            // Assert
            assertThat(feil.melding).isEqualTo("Oppgaven finnes ikke.")
            assertThat(feil.frontendFeilmelding).isEqualTo("Oppgaven finnes ikke.")
            assertThat(feil.cause).isNull()
        }

        @ParameterizedTest
        @ValueSource(ints = [403, 409, 500, 503])
        fun `oversetter andre HTTP-feil uten å videreføre responsinnhold`(httpStatus: Int) {
            // Arrange
            server
                .expect(ExpectedCount.times(if (httpStatus in 500..599) 3 else 1), requestTo(oppgaveUrl))
                .andRespond(withStatus(HttpStatus.valueOf(httpStatus)).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))

            // Act
            val feil = assertThrows(Feil::class.java) { service.hentOppgave(oppgaveId) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke hente oppgave (HTTP, HTTP $httpStatus).")
        }

        @Test
        fun `oversetter transportfeil uten HTTP-status`() {
            // Arrange
            server.expect(requestTo(oppgaveUrl)).andRespond(withException(IOException("intern-feildetalj")))

            // Act
            val feil = assertThrows(Feil::class.java) { service.hentOppgave(oppgaveId) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke hente oppgave (TRANSPORT).")
        }

        @Test
        fun `avviser tomt svar`() {
            // Arrange
            server.expect(requestTo(oppgaveUrl)).andRespond(withSuccess("", MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(Feil::class.java) { service.hentOppgave(oppgaveId) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke hente oppgave (UGYLDIG_RESPONS).")
        }

        @Test
        fun `oversetter ugyldig status i svaret til feil`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andRespond(withSuccess(oppgavesvar().replace("OPPRETTET", "UKJENT_STATUS"), MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(Feil::class.java) { service.hentOppgave(oppgaveId) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke hente oppgave (UGYLDIG_RESPONS).")
        }
    }

    @Nested
    inner class FerdigstillOppgave {
        @Test
        fun `sender bare versjon og ferdigstilt status og mapper svaret`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""{"versjon":7,"status":"FERDIGSTILT"}""", JsonCompareMode.STRICT))
                .andRespond(withSuccess(oppgavesvar(status = Status.FERDIGSTILT, versjon = 8), MediaType.APPLICATION_JSON))

            // Act
            val oppgave = service.ferdigstillOppgave(oppgaveId, versjon)

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave(status = Status.FERDIGSTILT, versjon = 8))
        }

        @Test
        fun `prøver på nytt etter midlertidig serverfeil med samme versjon og bare ferdigstilt status`() {
            // Arrange
            repeat(2) { forsøk ->
                server
                    .expect(requestTo(oppgaveUrl))
                    .andExpect(method(HttpMethod.PATCH))
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(content().json("""{"versjon":7,"status":"FERDIGSTILT"}""", JsonCompareMode.STRICT))
                    .andRespond(
                        if (forsøk == 0) {
                            withStatus(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_JSON).body(feilsvar())
                        } else {
                            withSuccess(oppgavesvar(status = Status.FERDIGSTILT, versjon = 8), MediaType.APPLICATION_JSON)
                        },
                    )
            }

            // Act
            val oppgave = service.ferdigstillOppgave(oppgaveId, versjon)

            // Assert
            assertThat(oppgave).isEqualTo(forventetOppgave(status = Status.FERDIGSTILT, versjon = 8))
        }

        @Test
        fun `kaster versjonskonflikt uten å hente eller prøve på nytt`() {
            // Arrange
            server
                .expect(requestTo(oppgaveUrl))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))

            // Act
            val feil = assertThrows(OppgaveVersjonskonfliktFeil::class.java) { service.ferdigstillOppgave(oppgaveId, versjon) }

            // Assert
            assertThat(feil.melding).isEqualTo("Oppgaven er endret. Hent oppgaven på nytt før du prøver igjen.")
            assertThat(feil.frontendFeilmelding).isEqualTo(feil.melding)
            assertThat(feil.cause).isNull()
        }

        @Test
        fun `kaster versjonskonflikt når retry etter serverfeil møter konflikt uten å hente eller prøve med ny versjon`() {
            // Arrange
            repeat(2) { forsøk ->
                server
                    .expect(requestTo(oppgaveUrl))
                    .andExpect(method(HttpMethod.PATCH))
                    .andExpect(content().json("""{"versjon":7,"status":"FERDIGSTILT"}""", JsonCompareMode.STRICT))
                    .andRespond(
                        if (forsøk == 0) {
                            withStatus(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.APPLICATION_JSON).body(feilsvar())
                        } else {
                            withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON).body(feilsvar())
                        },
                    )
            }

            // Act
            val feil = assertThrows(OppgaveVersjonskonfliktFeil::class.java) { service.ferdigstillOppgave(oppgaveId, versjon) }

            // Assert
            assertThat(feil.melding).isEqualTo("Oppgaven er endret. Hent oppgaven på nytt før du prøver igjen.")
            assertThat(feil.frontendFeilmelding).isEqualTo(feil.melding)
            assertThat(feil.cause).isNull()
        }

        @ParameterizedTest
        @ValueSource(ints = [403, 404, 500, 503])
        fun `oversetter andre HTTP-feil uten å videreføre responsinnhold`(httpStatus: Int) {
            // Arrange
            server
                .expect(ExpectedCount.times(if (httpStatus in 500..599) 3 else 1), requestTo(oppgaveUrl))
                .andRespond(withStatus(HttpStatus.valueOf(httpStatus)).contentType(MediaType.APPLICATION_JSON).body(feilsvar()))

            // Act
            val feil = assertThrows(Feil::class.java) { service.ferdigstillOppgave(oppgaveId, versjon) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke ferdigstille oppgave (HTTP, HTTP $httpStatus).")
        }

        @Test
        fun `oversetter transportfeil uten HTTP-status`() {
            // Arrange
            server.expect(requestTo(oppgaveUrl)).andRespond(withException(IOException("intern-feildetalj")))

            // Act
            val feil = assertThrows(Feil::class.java) { service.ferdigstillOppgave(oppgaveId, versjon) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke ferdigstille oppgave (TRANSPORT).")
        }

        @Test
        fun `oversetter ugyldig svar til feil`() {
            // Arrange
            server.expect(requestTo(oppgaveUrl)).andRespond(withSuccess("ikke-json", MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(Feil::class.java) { service.ferdigstillOppgave(oppgaveId, versjon) }

            // Assert
            verifiserUfarligFeil(feil, "Kunne ikke ferdigstille oppgave (UGYLDIG_RESPONS).")
        }
    }

    private fun opprettingsdata(
        id: UUID,
        oppgavetype: Oppgavetype = Oppgavetype.BehandleSak,
        enhet: BehandlendeEnhet = BehandlendeEnhet.Bergen,
        fagsakId: Long = this.fagsakId,
    ): OpprettOppgaveData =
        OpprettOppgaveData(
            id = id,
            fagsakId = fagsakId,
            oppgavetype = oppgavetype,
            behandlendeEnhet = enhet,
            aktivDato = aktivDato,
        )

    private fun oppgavesvar(
        status: Status = Status.OPPRETTET,
        versjon: Int = this.versjon,
        tema: String = "GRA",
        oppgavetype: String = "BEH_SAK",
    ): String =
        """
        {
          "id": $oppgaveId,
          "tildeltEnhetsnr": "4812",
          "tema": "$tema",
          "oppgavetype": "$oppgavetype",
          "versjon": $versjon,
          "prioritet": "NORM",
          "status": "${status.name}",
          "aktivDato": "$aktivDato"
        }
        """.trimIndent()

    private fun forventetOppgave(
        status: Status = Status.OPPRETTET,
        versjon: Int = this.versjon,
    ): Oppgave =
        Oppgave(
            id = oppgaveId,
            tildeltEnhetsnr = "4812",
            tema = "GRA",
            oppgavetype = "BEH_SAK",
            versjon = versjon,
            status = status,
            aktivDato = aktivDato,
        )

    private fun feilsvar(): String = """{"feilmelding":"intern-feildetalj"}"""

    private fun verifiserUfarligFeil(
        feil: Feil,
        forventetMelding: String,
    ) {
        assertThat(feil.melding).isEqualTo(forventetMelding).doesNotContain("intern-feildetalj", "ikke-json")
        assertThat(feil.frontendFeilmelding).isEqualTo("Noe gikk galt. Prøv igjen senere.")
        assertThat(feil.cause).isNull()
        assertThat(feil.suppressed).isEmpty()
    }
}
