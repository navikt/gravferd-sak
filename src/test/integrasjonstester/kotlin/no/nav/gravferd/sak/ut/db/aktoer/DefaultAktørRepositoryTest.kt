package no.nav.gravferd.sak.ut.db.aktoer

import no.nav.gravferd.sak.AbstractIntegrasjonstest
import no.nav.gravferd.sak.fake.FakeClockProvider.Companion.STANDARDTIDSPUNKT
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID

class DefaultAktørRepositoryTest : AbstractIntegrasjonstest() {
    @Autowired
    private lateinit var aktørRepository: DefaultAktørRepository

    @Nested
    inner class Opprett {
        @Test
        fun `lagrer aktør med oppgitt aktør-ID og opprettelsesinformasjon`() {
            // Arrange
            val aktørId = nyAktørId()

            // Act
            val opprettet = aktørRepository.opprett(aktørId)
            val hentet = aktørRepository.hent(aktørId)

            // Assert
            assertThat(hentet).isEqualTo(opprettet)
            assertThat(hentet?.aktørId).isEqualTo(aktørId)
            assertThat(hentet?.metadata?.opprettetAv).isEqualTo("VL")
            assertThat(hentet?.metadata?.opprettetTidspunkt).isEqualTo(STANDARDTIDSPUNKT)
            assertThat(hentet?.metadata?.endretAv).isEqualTo("VL")
            assertThat(hentet?.metadata?.endretTidspunkt).isEqualTo(STANDARDTIDSPUNKT)
        }
    }

    private fun nyAktørId() = "test-aktor-${UUID.randomUUID()}"
}
