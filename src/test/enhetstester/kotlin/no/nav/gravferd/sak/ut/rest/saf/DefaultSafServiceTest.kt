package no.nav.gravferd.sak.ut.rest.saf

import no.nav.familie.felles.klient.Feiltype
import no.nav.familie.felles.klient.KlientException
import no.nav.familie.felles.klient.retry.RetryKlientProperties
import no.nav.familie.saf.SafOboKlient
import no.nav.gravferd.sak.common.feil.BaseFeil
import no.nav.gravferd.sak.common.feil.Feil
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.common.feil.ManglerTilgangFeil
import no.nav.gravferd.sak.kjerne.saf.AvsenderMottaker
import no.nav.gravferd.sak.kjerne.saf.Bruker
import no.nav.gravferd.sak.kjerne.saf.Dato
import no.nav.gravferd.sak.kjerne.saf.Digitalpost
import no.nav.gravferd.sak.kjerne.saf.Dokumentinfo
import no.nav.gravferd.sak.kjerne.saf.Dokumentvariant
import no.nav.gravferd.sak.kjerne.saf.Fysiskpost
import no.nav.gravferd.sak.kjerne.saf.Journalpost
import no.nav.gravferd.sak.kjerne.saf.LogiskVedlegg
import no.nav.gravferd.sak.kjerne.saf.Sak
import no.nav.gravferd.sak.kjerne.saf.Utsendingsinfo
import no.nav.gravferd.sak.kjerne.saf.Varsel
import no.nav.gravferd.sak.ut.rest.saf.dto.HENT_JOURNALPOST
import no.nav.gravferd.sak.ut.rest.saf.dto.HENT_JOURNALPOSTER_FOR_BRUKER
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.contains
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
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.net.URI.create

class DefaultSafServiceTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val klient =
        SafOboKlient(
            create("https://saf.test"),
            builder.build(),
            RetryKlientProperties(enabled = false),
        )
    private val safService = DefaultSafService(klient)

    @AfterEach
    fun verifiserServer() {
        server.verify()
    }

    @Nested
    inner class HentJournalposterForBruker {
        @Test
        fun `sender riktig query og mapper alle metadatafeltene`() {
            // Arrange
            val journalstatuserMatcher =
                jsonPath(
                    "$.variables.journalstatuser",
                    contains("FERDIGSTILT", "JOURNALFOERT", "EKSPEDERT", "MOTTATT", "UNDER_ARBEID"),
                )
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andExpect(jsonPath("$.query").value(HENT_JOURNALPOSTER_FOR_BRUKER))
                .andExpect(jsonPath("$.variables.brukerId.id").value("12345678901"))
                .andExpect(jsonPath("$.variables.brukerId.type").value("FNR"))
                .andExpect(jsonPath("$.variables.antall").value(1000))
                .andExpect(jsonPath("$.variables.tema[0]").value("GRA"))
                .andExpect(journalstatuserMatcher)
                .andExpect(jsonPath("$.variables.journalposttype").doesNotExist())
                .andExpect(jsonPath("$.variables.journalstatus").doesNotExist())
                .andRespond(
                    withSuccess(
                        """
                        {"data":{"dokumentoversiktBruker":{"journalposter":[{
                          "journalpostId":"jp-1",
                          "journalposttype":"I",
                          "journalstatus":"JOURNALFOERT",
                          "tema":"GRA",
                          "tittel":"Søknad",
                          "behandlingstema":"ab0012",
                          "sak":{"datoOpprettet":"2025-01-01T10:00:00","fagsakId":"sak-1","fagsaksystem":"BA"},
                          "bruker":{"id":"12345678901","type":"FNR"},
                          "avsenderMottaker":{"id":"98765432109","type":"FNR","navn":"Avsender","land":"NO","erLikBruker":false},
                          "journalfoerendeEnhet":"1234",
                          "kanal":"NAV_NO",
                          "utsendingsinfo":{"varselSendt":[{"type":"EPOST","varslingstidspunkt":"2025-01-02T03:04:05"}],"fysiskpostSendt":{"adressetekstKonvolutt":"Adresse 1"},"digitalpostSendt":{"adresse":"digital adresse"}},
                          "dokumenter":[{"dokumentInfoId":"dok-1","tittel":"Vedtak","brevkode":"BREV1","dokumentstatus":"FERDIGSTILT","dokumentvarianter":[null,{"variantformat":"ARKIV","saksbehandlerHarTilgang":true}],"logiskeVedlegg":[null,{"logiskVedleggId":"vedlegg-1","tittel":"Vedlegg"}]}],
                          "relevanteDatoer":[{"dato":"2025-01-03T04:05:06","datotype":"DATO_OPPRETTET"}],
                          "eksternReferanseId":"ekstern-1"
                        }]}}}
                        """.trimIndent(),
                        MediaType.APPLICATION_JSON,
                    ),
                )

            // Act
            val journalposter = safService.hentJournalposterForBruker("12345678901")

            // Assert
            assertThat(journalposter)
                .containsExactly(
                    Journalpost(
                        journalpostId = "jp-1",
                        journalposttype = "I",
                        journalstatus = "JOURNALFOERT",
                        tema = "GRA",
                        tittel = "Søknad",
                        behandlingstema = "ab0012",
                        sak = Sak("2025-01-01T10:00:00", "sak-1", "BA"),
                        bruker = Bruker("12345678901", "FNR"),
                        avsenderMottaker = AvsenderMottaker("98765432109", "FNR", "Avsender", "NO", false),
                        journalførendeEnhet = "1234",
                        kanal = "NAV_NO",
                        utsendingsinfo =
                            Utsendingsinfo(
                                varselSendt = listOf(Varsel("EPOST", "2025-01-02T03:04:05")),
                                fysiskpostSendt = Fysiskpost("Adresse 1"),
                                digitalpostSendt = Digitalpost("digital adresse"),
                            ),
                        dokumenter =
                            listOf(
                                Dokumentinfo(
                                    dokumentInfoId = "dok-1",
                                    tittel = "Vedtak",
                                    brevkode = "BREV1",
                                    dokumentstatus = "FERDIGSTILT",
                                    dokumentvarianter = listOf(Dokumentvariant("ARKIV", true)),
                                    logiskeVedlegg = listOf(LogiskVedlegg("vedlegg-1", "Vedlegg")),
                                ),
                            ),
                        relevanteDatoer = listOf(Dato("2025-01-03T04:05:06", "DATO_OPPRETTET")),
                        eksternReferanseId = "ekstern-1",
                    ),
                )
        }

        @Test
        fun `utelater null-elementer, tåler manglende lister og bevarer null bruker og status`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andRespond(
                    withSuccess(
                        """
                        {"data":{"dokumentoversiktBruker":{"journalposter":[null,{
                          "journalpostId":"jp-2",
                          "journalstatus":null,
                          "bruker":null,
                          "dokumenter":[null],
                          "relevanteDatoer":[null]
                        },{
                          "journalpostId":"jp-3",
                          "journalstatus":"JOURNALFOERT",
                          "bruker":{"id":null,"type":null}
                        }]}}}
                        """.trimIndent(),
                        MediaType.APPLICATION_JSON,
                    ),
                )

            // Act
            val journalposter = safService.hentJournalposterForBruker("12345678901")

            // Assert
            assertThat(journalposter)
                .containsExactly(
                    Journalpost(
                        journalpostId = "jp-2",
                        journalposttype = null,
                        journalstatus = null,
                        tema = null,
                        tittel = null,
                        behandlingstema = null,
                        sak = null,
                        bruker = null,
                        avsenderMottaker = null,
                        journalførendeEnhet = null,
                        kanal = null,
                        utsendingsinfo = null,
                        dokumenter = emptyList(),
                        relevanteDatoer = emptyList(),
                        eksternReferanseId = null,
                    ),
                    Journalpost(
                        journalpostId = "jp-3",
                        journalposttype = null,
                        journalstatus = "JOURNALFOERT",
                        tema = null,
                        tittel = null,
                        behandlingstema = null,
                        sak = null,
                        bruker = Bruker(null, null),
                        avsenderMottaker = null,
                        journalførendeEnhet = null,
                        kanal = null,
                        utsendingsinfo = null,
                        dokumenter = emptyList(),
                        relevanteDatoer = emptyList(),
                        eksternReferanseId = null,
                    ),
                )
        }

        @Test
        fun `returnerer tom liste når SAF finner dokumentoversikt uten journalposter`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andRespond(withSuccess("""{"data":{"dokumentoversiktBruker":{"journalposter":[]}}}""", MediaType.APPLICATION_JSON))

            // Act
            val journalposter = safService.hentJournalposterForBruker("12345678901")

            // Assert
            assertThat(journalposter).isEmpty()
        }

        @Test
        fun `kaster feil når SAF mangler påkrevd oversikt`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andRespond(withSuccess("""{"data":{"dokumentoversiktBruker":{}}}""", MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil.melding).isEqualTo("Kunne ikke hente journalposter fra SAF.")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter 403 til ManglerTilgangFeil`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andRespond(feilRespons(403))

            // Act
            val feil = assertThrows(ManglerTilgangFeil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil.melding).isEqualTo("Mangler tilgang til SAF")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter 404 til IkkeFunnetFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(feilRespons(404))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke journalposter for bruker i SAF")
            assertTryggSafFeil(feil)
        }

        @ParameterizedTest
        @ValueSource(ints = [400, 401, 409, 500, 502, 503, 504])
        fun `oversetter andre HTTP statuser til generisk Feil`(status: Int) {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(feilRespons(status))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke hente journalposter fra SAF, HTTP $status.")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter ukjent GraphQL-feil uten HTTP-status til generisk Feil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("unknown_code"))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke hente journalposter fra SAF.")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `GraphQL not_found gir ikke tom oversikt`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("not_found"))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke journalposter for bruker i SAF")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `GraphQL forbidden oversettes til ManglerTilgangFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("forbidden"))

            // Act
            val feil = assertThrows(ManglerTilgangFeil::class.java) { safService.hentJournalposterForBruker("12345678901") }

            // Assert
            assertThat(feil.melding).isEqualTo("Mangler tilgang til SAF")
            assertTryggSafFeil(feil)
        }
    }

    @Nested
    inner class HentJournalpost {
        @Test
        fun `sender query med journalpostId og mapper alle metadatafeltene`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andExpect(jsonPath("$.query").value(HENT_JOURNALPOST))
                .andExpect(jsonPath("$.variables.journalpostId").value("jp-1"))
                .andRespond(
                    withSuccess(
                        """
                        {"data":{"journalpost":{
                          "journalpostId":"jp-1",
                          "journalposttype":"I",
                          "journalstatus":"JOURNALFOERT",
                          "tema":"GRA",
                          "tittel":"Søknad",
                          "behandlingstema":"ab0012",
                          "sak":{"datoOpprettet":"2025-01-01T10:00:00","fagsakId":"sak-1","fagsaksystem":"BA"},
                          "bruker":{"id":"12345678901","type":"FNR"},
                          "avsenderMottaker":{"id":"98765432109","type":"FNR","navn":"Avsender","land":"NO","erLikBruker":false},
                          "journalfoerendeEnhet":"1234",
                          "kanal":"NAV_NO",
                          "utsendingsinfo":{"varselSendt":[{"type":"EPOST","varslingstidspunkt":"2025-01-02T03:04:05"}],"fysiskpostSendt":{"adressetekstKonvolutt":"Adresse 1"},"digitalpostSendt":{"adresse":"digital adresse"}},
                          "dokumenter":[{"dokumentInfoId":"dok-1","tittel":"Vedtak","brevkode":"BREV1","dokumentstatus":"FERDIGSTILT","dokumentvarianter":[null,{"variantformat":"ARKIV","saksbehandlerHarTilgang":true}],"logiskeVedlegg":[null,{"logiskVedleggId":"vedlegg-1","tittel":"Vedlegg"}]}],
                          "relevanteDatoer":[{"dato":"2025-01-03T04:05:06","datotype":"DATO_OPPRETTET"}],
                          "eksternReferanseId":"ekstern-1"
                        }}}
                        """.trimIndent(),
                        MediaType.APPLICATION_JSON,
                    ),
                )

            // Act
            val journalpost = safService.hentJournalpost("jp-1")

            // Assert
            assertThat(journalpost)
                .isEqualTo(
                    Journalpost(
                        journalpostId = "jp-1",
                        journalposttype = "I",
                        journalstatus = "JOURNALFOERT",
                        tema = "GRA",
                        tittel = "Søknad",
                        behandlingstema = "ab0012",
                        sak = Sak("2025-01-01T10:00:00", "sak-1", "BA"),
                        bruker = Bruker("12345678901", "FNR"),
                        avsenderMottaker = AvsenderMottaker("98765432109", "FNR", "Avsender", "NO", false),
                        journalførendeEnhet = "1234",
                        kanal = "NAV_NO",
                        utsendingsinfo =
                            Utsendingsinfo(
                                varselSendt = listOf(Varsel("EPOST", "2025-01-02T03:04:05")),
                                fysiskpostSendt = Fysiskpost("Adresse 1"),
                                digitalpostSendt = Digitalpost("digital adresse"),
                            ),
                        dokumenter =
                            listOf(
                                Dokumentinfo(
                                    dokumentInfoId = "dok-1",
                                    tittel = "Vedtak",
                                    brevkode = "BREV1",
                                    dokumentstatus = "FERDIGSTILT",
                                    dokumentvarianter = listOf(Dokumentvariant("ARKIV", true)),
                                    logiskeVedlegg = listOf(LogiskVedlegg("vedlegg-1", "Vedlegg")),
                                ),
                            ),
                        relevanteDatoer = listOf(Dato("2025-01-03T04:05:06", "DATO_OPPRETTET")),
                        eksternReferanseId = "ekstern-1",
                    ),
                )
        }

        @Test
        fun `kaster IkkeFunnetFeil når SAF ikke finner journalposten`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/graphql"))
                .andRespond(withSuccess("""{"data":{"journalpost":null}}""", MediaType.APPLICATION_JSON))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentJournalpost("jp-ukjent") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke journalpost i SAF")
        }

        @Test
        fun `oversetter 403 til ManglerTilgangFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(feilRespons(403))

            // Act
            val feil = assertThrows(ManglerTilgangFeil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil.melding).isEqualTo("Mangler tilgang til SAF")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter 404 til IkkeFunnetFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(feilRespons(404))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke journalpost i SAF")
            assertTryggSafFeil(feil)
        }

        @ParameterizedTest
        @ValueSource(ints = [400, 401, 409, 500, 502, 503, 504])
        fun `oversetter andre HTTP statuser til generisk Feil`(status: Int) {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(feilRespons(status))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke hente journalpost fra SAF, HTTP $status.")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter ukjent GraphQL-feil uten HTTP-status til generisk Feil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("unknown_code"))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke hente journalpost fra SAF.")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `GraphQL forbidden oversettes til ManglerTilgangFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("forbidden"))

            // Act
            val feil = assertThrows(ManglerTilgangFeil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil.melding).isEqualTo("Mangler tilgang til SAF")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `GraphQL not_found oversettes til IkkeFunnetFeil`() {
            // Arrange
            server.expect(requestTo("https://saf.test/graphql")).andRespond(graphQlFeilRespons("not_found"))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentJournalpost("jp-1") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke journalpost i SAF")
            assertTryggSafFeil(feil)
        }
    }

    @Nested
    inner class HentDokument {
        @Test
        fun `henter arkivdokument og returnerer bytene uendret`() {
            // Arrange
            val dokument = byteArrayOf(0x00, 0x80.toByte(), 0xff.toByte())
            server
                .expect(requestTo("https://saf.test/rest/hentdokument/123/456/ARKIV"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(dokument, MediaType.APPLICATION_PDF))

            // Act
            val bytes = safService.hentDokument("123", "456")

            // Assert
            assertThat(bytes).containsExactly(*dokument)
        }

        @Test
        fun `oversetter 403 til ManglerTilgangFeil`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/rest/hentdokument/123/456/ARKIV"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(feilRespons(403))

            // Act
            val feil = assertThrows(ManglerTilgangFeil::class.java) { safService.hentDokument("123", "456") }

            // Assert
            assertThat(feil.melding).isEqualTo("Mangler tilgang til SAF")
            assertTryggSafFeil(feil)
        }

        @Test
        fun `oversetter 404 til IkkeFunnetFeil`() {
            // Arrange
            server
                .expect(requestTo("https://saf.test/rest/hentdokument/123/456/ARKIV"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(feilRespons(404))

            // Act
            val feil = assertThrows(IkkeFunnetFeil::class.java) { safService.hentDokument("123", "456") }

            // Assert
            assertThat(feil.melding).isEqualTo("Fant ikke dokument i SAF")
            assertTryggSafFeil(feil)
        }

        @ParameterizedTest
        @ValueSource(ints = [400, 401, 409, 500, 502, 503, 504])
        fun `oversetter andre HTTP statuser til generisk Feil`(status: Int) {
            // Arrange
            server
                .expect(requestTo("https://saf.test/rest/hentdokument/123/456/ARKIV"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(feilRespons(status))

            // Act
            val feil = assertThrows(Feil::class.java) { safService.hentDokument("123", "456") }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke hente dokument fra SAF, HTTP $status.")
            assertTryggSafFeil(feil)
        }
    }

    @ParameterizedTest
    @EnumSource(SafKall::class)
    fun `skjermer klientfeil pakket inn av SAF-klienten`(kall: SafKall) {
        // Arrange
        val statuser = listOf(403, 404, 500, null)
        statuser.forEach { status ->
            server
                .expect(requestTo(kall.url))
                .andRespond {
                    throw KlientException(
                        Feiltype.HTTP,
                        status,
                        message = "BASE_KLIENT_SECRET_MARKER",
                    )
                }
        }

        statuser.forEach {
            // Act
            val feil = assertThrows(BaseFeil::class.java) { kall.utfør(safService) }

            // Assert
            assertThat(feil).isExactlyInstanceOf(Feil::class.java)
            assertThat(feil.melding).isEqualTo("Kunne ikke ${kall.operasjon} fra SAF.")
            assertTryggSafFeil(feil)
        }
    }

    private fun feilRespons(status: Int) =
        withStatus(HttpStatus.valueOf(status))
            .contentType(MediaType.APPLICATION_JSON)
            .body("""{"message":"HTTP_SECRET_MARKER","errors":[{"secret":"HTTP_EXTENSION_MARKER"}]}""")

    private fun graphQlFeilRespons(kode: String) =
        withSuccess(
            """{"errors":[{"message":"GRAPHQL_SECRET_MARKER","extensions":{"code":"$kode","secret":"GRAPHQL_EXTENSION_MARKER"}}]}""",
            MediaType.APPLICATION_JSON,
        )

    private fun assertTryggSafFeil(feil: BaseFeil) {
        val feilmeldinger = "${feil.message} ${feil.stackTraceToString()}"
        assertThat(feilmeldinger)
            .doesNotContain(
                "HTTP_SECRET_MARKER",
                "HTTP_EXTENSION_MARKER",
                "GRAPHQL_SECRET_MARKER",
                "GRAPHQL_EXTENSION_MARKER",
                "BASE_KLIENT_SECRET_MARKER",
            )
        assertThat(feil.frontendFeilmelding)
            .doesNotContain(
                "HTTP_SECRET_MARKER",
                "HTTP_EXTENSION_MARKER",
                "GRAPHQL_SECRET_MARKER",
                "GRAPHQL_EXTENSION_MARKER",
                "BASE_KLIENT_SECRET_MARKER",
            )
        assertThat(feil.cause).isNull()
        assertThat(feil.suppressed).isEmpty()
    }

    enum class SafKall(
        val url: String,
        val operasjon: String,
        val ikkeFunnetMelding: String,
        val utfør: (DefaultSafService) -> Any,
    ) {
        JOURNALPOSTER(
            "https://saf.test/graphql",
            "hente journalposter",
            "Fant ikke journalposter for bruker i SAF",
            { it.hentJournalposterForBruker("12345678901") },
        ),
        JOURNALPOST(
            "https://saf.test/graphql",
            "hente journalpost",
            "Fant ikke journalpost i SAF",
            { it.hentJournalpost("jp-1") },
        ),
        DOKUMENT(
            "https://saf.test/rest/hentdokument/123/456/ARKIV",
            "hente dokument",
            "Fant ikke dokument i SAF",
            { it.hentDokument("123", "456") },
        ),
    }
}
