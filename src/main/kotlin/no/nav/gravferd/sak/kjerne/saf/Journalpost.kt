package no.nav.gravferd.sak.kjerne.saf

data class Journalpost(
    val journalpostId: String,
    val journalposttype: String?,
    val journalstatus: String?,
    val tema: String?,
    val tittel: String?,
    val behandlingstema: String?,
    val sak: Sak?,
    val bruker: Bruker?,
    val avsenderMottaker: AvsenderMottaker?,
    val journalførendeEnhet: String?,
    val kanal: String?,
    val utsendingsinfo: Utsendingsinfo?,
    val dokumenter: List<Dokumentinfo>,
    val relevanteDatoer: List<Dato>,
    val eksternReferanseId: String?,
) {
    override fun toString(): String = "Journalpost"
}

data class Sak(
    val datoOpprettet: String?,
    val fagsakId: String?,
    val fagsaksystem: String?,
) {
    override fun toString(): String = "Sak"
}

data class Bruker(
    val id: String?,
    val type: String?,
) {
    override fun toString(): String = "Bruker"
}

data class AvsenderMottaker(
    val id: String?,
    val type: String?,
    val navn: String?,
    val land: String?,
    val erLikBruker: Boolean,
) {
    override fun toString(): String = "AvsenderMottaker"
}

data class Utsendingsinfo(
    val varselSendt: List<Varsel>,
    val fysiskpostSendt: Fysiskpost?,
    val digitalpostSendt: Digitalpost?,
) {
    override fun toString(): String = "Utsendingsinfo"
}

data class Varsel(
    val type: String,
    val varslingstidspunkt: String?,
)

data class Fysiskpost(
    val adressetekstKonvolutt: String,
) {
    override fun toString(): String = "Fysiskpost"
}

data class Digitalpost(
    val adresse: String,
) {
    override fun toString(): String = "Digitalpost"
}

data class Dokumentinfo(
    val dokumentInfoId: String,
    val tittel: String?,
    val brevkode: String?,
    val dokumentstatus: String?,
    val dokumentvarianter: List<Dokumentvariant>,
    val logiskeVedlegg: List<LogiskVedlegg>,
) {
    override fun toString(): String = "Dokumentinfo"
}

data class Dokumentvariant(
    val variantformat: String,
    val saksbehandlerHarTilgang: Boolean,
)

data class LogiskVedlegg(
    val logiskVedleggId: String,
    val tittel: String?,
) {
    override fun toString(): String = "LogiskVedlegg"
}

data class Dato(
    val dato: String,
    val datotype: String,
)
