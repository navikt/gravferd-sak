package no.nav.gravferd.sak.kjerne.oppgave

enum class Oppgavetype(
    val verdi: String,
) {
    BehandleSak("BEH_SAK"),
    GodkjenneVedtak("GOD_VED"),
    BehandleUnderkjentVedtak("BEH_UND_VED"),
    Journalføring("JFR"),
}
