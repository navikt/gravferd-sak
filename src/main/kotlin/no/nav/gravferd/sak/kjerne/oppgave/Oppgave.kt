package no.nav.gravferd.sak.kjerne.oppgave

import java.time.LocalDate

data class Oppgave(
    val id: Long,
    val tildeltEnhetsnr: String,
    val tema: String,
    val oppgavetype: String,
    val versjon: Int,
    val status: Status,
    val aktivDato: LocalDate,
)

enum class Status {
    OPPRETTET,
    AAPNET,
    UNDER_BEHANDLING,
    FERDIGSTILT,
    FEILREGISTRERT,
}
