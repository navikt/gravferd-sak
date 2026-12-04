package no.nav.gravferd.sak.kjerne.saf

interface SafService {
    fun hentJournalposterForBruker(personident: String): List<Journalpost>

    fun hentJournalpost(journalpostId: String): Journalpost

    fun hentDokument(
        journalpostId: String,
        dokumentInfoId: String,
    ): ByteArray
}
