package no.nav.gravferd.sak.ut.rest.saf

import no.nav.familie.felles.klient.KlientException
import no.nav.familie.saf.SafOboKlient
import no.nav.gravferd.sak.common.feil.IkkeFunnetFeil
import no.nav.gravferd.sak.common.tilMap
import no.nav.gravferd.sak.kjerne.saf.AvsenderMottaker
import no.nav.gravferd.sak.kjerne.saf.Bruker
import no.nav.gravferd.sak.kjerne.saf.Dato
import no.nav.gravferd.sak.kjerne.saf.Digitalpost
import no.nav.gravferd.sak.kjerne.saf.Dokumentinfo
import no.nav.gravferd.sak.kjerne.saf.Dokumentvariant
import no.nav.gravferd.sak.kjerne.saf.Fysiskpost
import no.nav.gravferd.sak.kjerne.saf.Journalpost
import no.nav.gravferd.sak.kjerne.saf.LogiskVedlegg
import no.nav.gravferd.sak.kjerne.saf.SafService
import no.nav.gravferd.sak.kjerne.saf.Sak
import no.nav.gravferd.sak.kjerne.saf.Utsendingsinfo
import no.nav.gravferd.sak.kjerne.saf.Varsel
import no.nav.gravferd.sak.ut.rest.common.håndterKlientException
import no.nav.gravferd.sak.ut.rest.saf.dto.HENT_JOURNALPOST
import no.nav.gravferd.sak.ut.rest.saf.dto.HENT_JOURNALPOSTER_FOR_BRUKER
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.BrukerIdType
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Journalstatus.EKSPEDERT
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Journalstatus.FERDIGSTILT
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Journalstatus.JOURNALFOERT
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Journalstatus.MOTTATT
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Journalstatus.UNDER_ARBEID
import no.nav.gravferd.sak.ut.rest.saf.dto.enums.Tema
import no.nav.gravferd.sak.ut.rest.saf.dto.inputs.BrukerIdInput
import org.springframework.stereotype.Component
import no.nav.gravferd.sak.ut.rest.saf.dto.HentJournalpost.Result as HentJournalpostResult
import no.nav.gravferd.sak.ut.rest.saf.dto.HentJournalpost.Variables as HentJournalpostVariables
import no.nav.gravferd.sak.ut.rest.saf.dto.HentJournalposterForBruker.Result as HentJournalpostForBrukerResult
import no.nav.gravferd.sak.ut.rest.saf.dto.HentJournalposterForBruker.Variables as HentJournalpostForBrukerVariables
import no.nav.gravferd.sak.ut.rest.saf.dto.responses.Journalpost as SafJournalpostDto

@Component
class DefaultSafService(
    private val safKlient: SafOboKlient,
) : SafService {
    override fun hentJournalposterForBruker(personident: String): List<Journalpost> {
        val resultat =
            try {
                safKlient.hent<HentJournalpostForBrukerResult>(
                    HENT_JOURNALPOSTER_FOR_BRUKER,
                    HentJournalpostForBrukerVariables(
                        brukerId = BrukerIdInput(personident, BrukerIdType.FNR),
                        antall = 1000,
                        tema = listOf(Tema.GRA),
                        journalstatuser = listOf(FERDIGSTILT, JOURNALFOERT, EKSPEDERT, MOTTATT, UNDER_ARBEID),
                    ).tilMap(),
                )
            } catch (exception: KlientException) {
                håndterKlientException(
                    exception = exception,
                    tjeneste = "SAF",
                    operasjon = "hente journalposter",
                    ikkeFunnetMelding = ikkeFunnetMelding("journalposter for bruker"),
                )
            }

        return resultat
            .dokumentoversiktBruker
            .journalposter
            .filterNotNull()
            .map { it.tilJournalpost() }
    }

    override fun hentJournalpost(journalpostId: String): Journalpost {
        val resultat =
            try {
                safKlient.hent<HentJournalpostResult>(
                    HENT_JOURNALPOST,
                    HentJournalpostVariables(journalpostId).tilMap(),
                )
            } catch (exception: KlientException) {
                håndterKlientException(
                    exception = exception,
                    tjeneste = "SAF",
                    operasjon = "hente journalpost",
                    ikkeFunnetMelding = ikkeFunnetMelding("journalpost"),
                )
            }

        return resultat.journalpost?.tilJournalpost() ?: throw IkkeFunnetFeil(ikkeFunnetMelding("journalpost"))
    }

    override fun hentDokument(
        journalpostId: String,
        dokumentInfoId: String,
    ): ByteArray =
        try {
            safKlient.hentDokument(journalpostId, dokumentInfoId)
        } catch (exception: KlientException) {
            håndterKlientException(
                exception = exception,
                tjeneste = "SAF",
                operasjon = "hente dokument",
                ikkeFunnetMelding = ikkeFunnetMelding("dokument"),
            )
        }
}

private fun ikkeFunnetMelding(objekt: String): String = "Fant ikke $objekt i SAF"

private fun SafJournalpostDto.tilJournalpost() =
    Journalpost(
        journalpostId = journalpostId,
        journalposttype = journalposttype?.name,
        journalstatus = journalstatus?.name,
        tema = tema?.name,
        tittel = tittel,
        behandlingstema = behandlingstema,
        sak =
            sak?.let {
                Sak(
                    datoOpprettet = it.datoOpprettet,
                    fagsakId = it.fagsakId,
                    fagsaksystem = it.fagsaksystem,
                )
            },
        bruker =
            bruker?.let {
                Bruker(
                    id = it.id,
                    type = it.type?.name,
                )
            },
        avsenderMottaker =
            avsenderMottaker?.let {
                AvsenderMottaker(
                    id = it.id,
                    type = it.type?.name,
                    navn = it.navn,
                    land = it.land,
                    erLikBruker = it.erLikBruker,
                )
            },
        journalførendeEnhet = journalfoerendeEnhet,
        kanal = kanal?.name,
        utsendingsinfo =
            utsendingsinfo?.let {
                Utsendingsinfo(
                    varselSendt =
                        it.varselSendt.map { varsel ->
                            Varsel(
                                type = varsel.type,
                                varslingstidspunkt = varsel.varslingstidspunkt,
                            )
                        },
                    fysiskpostSendt =
                        it.fysiskpostSendt?.let { fysiskpost ->
                            Fysiskpost(adressetekstKonvolutt = fysiskpost.adressetekstKonvolutt)
                        },
                    digitalpostSendt =
                        it.digitalpostSendt?.let { digitalpost ->
                            Digitalpost(adresse = digitalpost.adresse)
                        },
                )
            },
        dokumenter =
            dokumenter.orEmpty().filterNotNull().map { dokument ->
                Dokumentinfo(
                    dokumentInfoId = dokument.dokumentInfoId,
                    tittel = dokument.tittel,
                    brevkode = dokument.brevkode,
                    dokumentstatus = dokument.dokumentstatus?.name,
                    dokumentvarianter =
                        dokument.dokumentvarianter.filterNotNull().map { variant ->
                            Dokumentvariant(
                                variantformat = variant.variantformat.name,
                                saksbehandlerHarTilgang = variant.saksbehandlerHarTilgang,
                            )
                        },
                    logiskeVedlegg =
                        dokument.logiskeVedlegg.filterNotNull().map { vedlegg ->
                            LogiskVedlegg(
                                logiskVedleggId = vedlegg.logiskVedleggId,
                                tittel = vedlegg.tittel,
                            )
                        },
                )
            },
        relevanteDatoer =
            relevanteDatoer.orEmpty().filterNotNull().map { dato ->
                Dato(dato = dato.dato, datotype = dato.datotype.name)
            },
        eksternReferanseId = eksternReferanseId,
    )
