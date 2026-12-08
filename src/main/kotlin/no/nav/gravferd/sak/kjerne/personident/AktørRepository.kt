package no.nav.gravferd.sak.kjerne.personident

interface AktørRepository {
    fun opprett(aktørId: String): Aktør

    fun hent(aktørId: String): Aktør?
}
