package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.AbstractIntegrasjonstest
import no.nav.gravferd.sak.fake.FakeClockProvider.Companion.STANDARDTIDSPUNKT
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.core.context.SecurityContextHolder
import java.util.UUID

class DefaultAktørRepositoryTest : AbstractIntegrasjonstest() {
    @Autowired
    private lateinit var aktørRepository: DefaultAktørRepository

    @AfterEach
    fun ryddOpp() = SecurityContextHolder.clearContext()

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

    private fun nyAktørId() = "syntetisk-aktor-${UUID.randomUUID()}"
}
