package no.nav.gravferd.sak.kjerne.saf

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class JournalpostTest {
    @Nested
    inner class ToString {
        @Test
        fun `viser bare klassenavn for journalpost og undertyper med personopplysninger`() {
            // Arrange
            val sak = Sak(null, "sak-id", "GRA")
            val bruker = Bruker("bruker-id", "FNR")
            val avsenderMottaker = AvsenderMottaker("avsender-id", "FNR", "Testnavn", "NO", false)
            val fysiskpost = Fysiskpost("Testveien 1")
            val digitalpost = Digitalpost("test@example.invalid")
            val utsendingsinfo = Utsendingsinfo(emptyList(), fysiskpost, digitalpost)
            val vedlegg = LogiskVedlegg("vedlegg-id", "Vedleggstittel")
            val dokument = Dokumentinfo("dokument-id", "Dokumenttittel", null, null, emptyList(), listOf(vedlegg))
            val journalpost =
                Journalpost(
                    journalpostId = "journalpost-id",
                    journalposttype = "I",
                    journalstatus = "JOURNALFOERT",
                    tema = "GRA",
                    tittel = "Journalposttittel",
                    behandlingstema = null,
                    sak = sak,
                    bruker = bruker,
                    avsenderMottaker = avsenderMottaker,
                    journalførendeEnhet = null,
                    kanal = null,
                    utsendingsinfo = utsendingsinfo,
                    dokumenter = listOf(dokument),
                    relevanteDatoer = emptyList(),
                    eksternReferanseId = "ekstern-id",
                )

            // Assert
            assertThat("$journalpost").isEqualTo("Journalpost")
            assertThat("$sak").isEqualTo("Sak")
            assertThat("$bruker").isEqualTo("Bruker")
            assertThat("$avsenderMottaker").isEqualTo("AvsenderMottaker")
            assertThat("$utsendingsinfo").isEqualTo("Utsendingsinfo")
            assertThat("$fysiskpost").isEqualTo("Fysiskpost")
            assertThat("$digitalpost").isEqualTo("Digitalpost")
            assertThat("$dokument").isEqualTo("Dokumentinfo")
            assertThat("$vedlegg").isEqualTo("LogiskVedlegg")
        }
    }
}
