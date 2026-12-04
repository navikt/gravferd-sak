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
)

data class Sak(
    val datoOpprettet: String?,
    val fagsakId: String?,
    val fagsaksystem: String?,
)

data class Bruker(
    val id: String?,
    val type: String?,
)

data class AvsenderMottaker(
    val id: String?,
    val type: String?,
    val navn: String?,
    val land: String?,
    val erLikBruker: Boolean,
)

data class Utsendingsinfo(
    val varselSendt: List<Varsel>,
    val fysiskpostSendt: Fysiskpost?,
    val digitalpostSendt: Digitalpost?,
)

data class Varsel(
    val type: String,
    val varslingstidspunkt: String?,
)

data class Fysiskpost(
    val adressetekstKonvolutt: String,
)

data class Digitalpost(
    val adresse: String,
)

data class Dokumentinfo(
    val dokumentInfoId: String,
    val tittel: String?,
    val brevkode: String?,
    val dokumentstatus: String?,
    val dokumentvarianter: List<Dokumentvariant>,
    val logiskeVedlegg: List<LogiskVedlegg>,
)

data class Dokumentvariant(
    val variantformat: String,
    val saksbehandlerHarTilgang: Boolean,
)

data class LogiskVedlegg(
    val logiskVedleggId: String,
    val tittel: String?,
)

data class Dato(
    val dato: String,
    val datotype: String,
)
