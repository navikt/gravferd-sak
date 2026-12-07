package no.nav.gravferd.sak.fake

import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.kjerne.saf.Journalpost
import no.nav.gravferd.sak.kjerne.saf.SafService

class FakeSafService : SafService {
    private val journalposterPerPerson = ThreadLocal.withInitial { mutableMapOf<String, MutableList<Journalpost>>() }
    private val journalposterPerId = ThreadLocal.withInitial { mutableMapOf<String, Journalpost>() }
    private val dokumenter = ThreadLocal.withInitial { mutableMapOf<Pair<String, String>, ByteArray>() }

    override fun hentJournalposterForBruker(personident: String): List<Journalpost> =
        journalposterPerPerson.get()[personident]?.toList() ?: emptyList()

    override fun hentJournalpost(journalpostId: String): Journalpost =
        journalposterPerId.get()[journalpostId] ?: throw IkkeFunnetFeil("Fant ikke journalpost i SAF")

    override fun hentDokument(
        journalpostId: String,
        dokumentInfoId: String,
    ): ByteArray =
        dokumenter.get()[journalpostId to dokumentInfoId]?.copyOf()
            ?: throw IkkeFunnetFeil("Fant ikke dokument i SAF")

    fun leggTilJournalpost(
        personident: String,
        journalpost: Journalpost,
    ) {
        journalposterPerPerson.get().getOrPut(personident) { mutableListOf() }.add(journalpost)
        journalposterPerId.get()[journalpost.journalpostId] = journalpost
    }

    fun leggTilDokument(
        journalpostId: String,
        dokumentInfoId: String,
        bytes: ByteArray,
    ) {
        dokumenter.get()[journalpostId to dokumentInfoId] = bytes.copyOf()
    }

    fun nullstill() {
        journalposterPerPerson.remove()
        journalposterPerId.remove()
        dokumenter.remove()
    }
}
