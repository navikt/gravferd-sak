package no.nav.gravferd.sak.ut.rest.pdl

import no.nav.familie.felles.klient.retry.RetryKlientProperties
import no.nav.familie.pdl.PdlHybridKlient
import no.nav.gravferd.sak.common.feil.BaseFeil
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.common.feil.ManglerTilgangFeil
import no.nav.gravferd.sak.kjerne.person.Person
import no.nav.gravferd.sak.ut.rest.pdl.dto.HENT_PERSONOPPLYSNINGER
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.net.URI
import java.time.LocalDate

class DefaultPdlServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val klient =
        PdlHybridKlient(
            URI.create("https://pdl.test"),
            builder.build(),
            "behandlingsnummer",
            RetryKlientProperties(enabled = false),
        )
    private val pdlService = DefaultPdlService(klient)

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Test
    fun `henter og mapper personopplysninger`() {
        // Arrange
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andExpect(jsonPath("$.query").value(HENT_PERSONOPPLYSNINGER))
            .andExpect(jsonPath("$.variables.ident").value("ident"))
            .andExpect(header("Behandlingsnummer", "behandlingsnummer"))
            .andRespond(
                withSuccess(
                    """
                    {"data":{"person":{
                      "navn":[{"fornavn":"Fornavn","mellomnavn":"Mellomnavn","etternavn":"Etternavn"}],
                      "foedselsdato":[{"foedselsdato":"1950-01-31"}],
                      "doedsfall":[{"doedsdato":"2026-11-01"}]
                    }}}
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val person = pdlService.hentPerson("ident")

        // Assert
        assertThat(person)
            .isEqualTo(
                Person(
                    navn = "Fornavn Mellomnavn Etternavn",
                    fødselsdato = LocalDate.of(1950, 1, 31),
                    dødsdato = LocalDate.of(2026, 11, 1),
                ),
            )
    }

    @Test
    fun `utelater manglende mellomnavn og gir null for manglende datoer`() {
        // Arrange
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(
                withSuccess(
                    """
                    {"data":{"person":{
                      "navn":[{"fornavn":"Fornavn","mellomnavn":null,"etternavn":"Etternavn"}],
                      "foedselsdato":[{"foedselsdato":null}],
                      "doedsfall":[]
                    }}}
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val person = pdlService.hentPerson("test-ident-2")

        // Assert
        val forventetPerson = Person(navn = "Fornavn Etternavn", fødselsdato = null, dødsdato = null)
        assertThat(person).isEqualTo(forventetPerson)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("httpFeilSvar")
    fun `oversetter HTTP-feil uten å lekke klientdetaljer`(
        beskrivelse: String,
        status: Int,
        forventetFeiltype: Class<out BaseFeil>,
        forventetMelding: String,
    ) {
        // Arrange
        val sensitivVerdi = "HTTP_BODY_MARKER_$status"
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(withStatus(HttpStatus.valueOf(status)).body(sensitivVerdi).contentType(MediaType.APPLICATION_JSON))

        // Act
        val feil = assertThrows(BaseFeil::class.java) { pdlService.hentPerson("ident") }

        // Assert
        assertIngenSensitiveFeildetaljer(feil, forventetFeiltype, forventetMelding, sensitivVerdi)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("graphqlFeilSvar")
    fun `oversetter GraphQL-feil uten å lekke klientdetaljer`(
        beskrivelse: String,
        graphqlKode: String,
        forventetFeiltype: Class<out BaseFeil>,
        forventetMelding: String,
    ) {
        // Arrange
        val sensitivVerdi = "GRAPHQL_ERROR_MARKER_$graphqlKode"
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(
                withSuccess(
                    """{"data":{"person":null},"errors":[{"message":"$sensitivVerdi","extensions":{"code":"$graphqlKode"}}]}""",
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val feil = assertThrows(BaseFeil::class.java) { pdlService.hentPerson("ident") }

        // Assert
        assertIngenSensitiveFeildetaljer(feil, forventetFeiltype, forventetMelding, sensitivVerdi)
    }

    @Test
    fun `kaster IkkeFunnetFeil når person mangler`() {
        // Arrange
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(withSuccess("""{"data":{"person":null}}""", MediaType.APPLICATION_JSON))

        // Act
        val feil = assertThrows(IkkeFunnetFeil::class.java) { pdlService.hentPerson("ident") }

        // Assert
        assertThat(feil.melding).isEqualTo("Fant ikke person i PDL").doesNotContain("ident")
    }

    @Test
    fun `kaster Feil når navn mangler`() {
        // Arrange
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(
                withSuccess(
                    """{"data":{"person":{"navn":[],"foedselsdato":[],"doedsfall":[]}}}""",
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val feil = assertThrows(Feil::class.java) { pdlService.hentPerson("ident") }

        // Assert
        assertThat(feil.melding).isEqualTo("Person i PDL mangler navn").doesNotContain("ident")
    }

    @Test
    fun `velger første ikke-null fødselsdato og dødsdato`() {
        // Arrange
        server
            .expect(requestTo("https://pdl.test/graphql"))
            .andRespond(
                withSuccess(
                    """
                    {"data":{"person":{
                      "navn":[{"fornavn":"Fornavn","mellomnavn":null,"etternavn":"Etternavn"}],
                      "foedselsdato":[
                        {"foedselsdato":null},
                        {"foedselsdato":"1950-01-31"},
                        {"foedselsdato":"1960-02-01"}
                      ],
                      "doedsfall":[
                        {"doedsdato":null},
                        {"doedsdato":"2025-03-04"},
                        {"doedsdato":"2026-04-05"}
                      ]
                    }}}
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        // Act
        val person = pdlService.hentPerson("ident")

        // Assert
        val forventetPerson =
            Person(
                navn = "Fornavn Etternavn",
                fødselsdato = LocalDate.of(1950, 1, 31),
                dødsdato = LocalDate.of(2025, 3, 4),
            )

        assertThat(person).isEqualTo(forventetPerson)
    }

    companion object {
        @JvmStatic
        fun httpFeilSvar(): List<Arguments> =
            listOf(
                Arguments.of("403", 403, ManglerTilgangFeil::class.java, "Mangler tilgang til PDL"),
                Arguments.of("404", 404, IkkeFunnetFeil::class.java, "Fant ikke person i PDL"),
                Arguments.of("400", 400, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 400."),
                Arguments.of("401", 401, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 401."),
                Arguments.of("500", 500, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 500."),
                Arguments.of("502", 502, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 502."),
                Arguments.of("503", 503, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 503."),
                Arguments.of("504", 504, Feil::class.java, "Kunne ikke hente person fra PDL, HTTP 504."),
            )

        @JvmStatic
        fun graphqlFeilSvar(): List<Arguments> =
            listOf(
                Arguments.of(
                    "not_found",
                    "not_found",
                    IkkeFunnetFeil::class.java,
                    "Fant ikke person i PDL",
                ),
                Arguments.of(
                    "forbidden (unauthorized)",
                    "unauthorized",
                    ManglerTilgangFeil::class.java,
                    "Mangler tilgang til PDL",
                ),
                Arguments.of("ukjent", "ukjent", Feil::class.java, "Kunne ikke hente person fra PDL."),
            )
    }

    private fun assertIngenSensitiveFeildetaljer(
        feil: BaseFeil,
        forventetFeiltype: Class<out BaseFeil>,
        forventetMelding: String,
        sensitivVerdi: String,
    ) {
        assertThat(feil).isExactlyInstanceOf(forventetFeiltype)
        assertThat(feil.melding).isEqualTo(forventetMelding)
        assertThat("${feil.message} ${feil.frontendFeilmelding} ${feil.stackTraceToString()}").doesNotContain(sensitivVerdi)
        assertThat(feil.cause).isNull()
        assertThat(feil.suppressed).isEmpty()
    }
}
