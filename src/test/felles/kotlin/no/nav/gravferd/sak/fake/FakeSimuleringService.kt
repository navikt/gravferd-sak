package no.nav.gravferd.sak.fake

import no.nav.familie.kontrakter.felles.oppdrag.Utbetalingsoppdrag
import no.nav.familie.kontrakter.felles.simulering.DetaljertSimuleringResultat
import no.nav.gravferd.sak.kjerne.simulering.SimuleringService

class FakeSimuleringService : SimuleringService {
    private val resultat = ThreadLocal.withInitial { DetaljertSimuleringResultat(emptyList()) }

    override fun simuler(utbetalingsoppdrag: Utbetalingsoppdrag): DetaljertSimuleringResultat = resultat.get()

    fun settResultat(simuleringResultat: DetaljertSimuleringResultat) = resultat.set(simuleringResultat)

    fun nullstill() = resultat.remove()
}
