package no.nav.gravferd.sak.ut.db.personident

import no.nav.gravferd.sak.AbstractIntegrasjonstest
import no.nav.gravferd.sak.fake.FakeClockProvider.Companion.STANDARDTIDSPUNKT
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.catchThrowable
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.core.context.SecurityContextHolder
import java.sql.SQLException
import java.util.UUID

class DefaultPersonidentRepositoryTest : AbstractIntegrasjonstest() {
    @Autowired
    private lateinit var aktørRepository: DefaultAktørRepository

    @Autowired
    private lateinit var personidentRepository: DefaultPersonidentRepository

    @AfterEach
    fun ryddOpp() = SecurityContextHolder.clearContext()

    @Nested
    inner class Opprett {
        @Test
        fun `lagrer aktiv personident uten sluttidspunkt og knytter til aktør`() {
            // Arrange
            val aktørId = nyAktørId()
            aktørRepository.opprett(aktørId)
            val fødselsnummer = nyIdent()

            // Act
            val opprettet = personidentRepository.opprett(fødselsnummer, aktørId, aktiv = true, gjelderTil = null)
            val hentet = personidentRepository.hent(fødselsnummer)

            // Assert
            assertThat(hentet).isEqualTo(opprettet)
            assertThat(hentet?.fødselsnummer).isEqualTo(fødselsnummer)
            assertThat(hentet?.aktørId).isEqualTo(aktørId)
            assertThat(hentet?.aktiv).isTrue()
            assertThat(hentet?.gjelderTil).isNull()
            assertThat(hentet?.metadata?.opprettetAv).isEqualTo("VL")
            assertThat(hentet?.metadata?.opprettetTidspunkt).isEqualTo(STANDARDTIDSPUNKT)
            assertThat(hentet?.metadata?.endretAv).isEqualTo("VL")
            assertThat(hentet?.metadata?.endretTidspunkt).isEqualTo(STANDARDTIDSPUNKT)
        }

        @Test
        fun `kaster feil når aktøren ikke finnes`() {
            // Arrange
            val fødselsnummer = nyIdent()
            val aktørId = nyAktørId()

            // Act
            val feil =
                catchThrowable {
                    personidentRepository.opprett(fødselsnummer, aktørId, aktiv = true, gjelderTil = null)
                }

            // Assert
            assertThat(feil).isInstanceOf(DataIntegrityViolationException::class.java)
            assertThat(feil).rootCause().isInstanceOfSatisfying(SQLException::class.java) {
                assertThat(it.sqlState).isEqualTo("23503")
            }
        }

        @Test
        fun `kaster feil når aktøren allerede har en aktiv personident`() {
            // Arrange
            val aktørId = opprettAktør()
            personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)

            // Act
            val feil =
                catchThrowable {
                    personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)
                }

            // Assert
            assertThat(feil).isInstanceOf(DataIntegrityViolationException::class.java)
            assertThat(feil).rootCause().isInstanceOfSatisfying(SQLException::class.java) {
                assertThat(it.sqlState).isEqualTo("23505")
            }
        }
    }

    private fun opprettAktør(): String = nyAktørId().also(aktørRepository::opprett)

    private fun nyAktørId() = "syntetisk-aktor-${UUID.randomUUID()}"

    private fun nyIdent() = "syntetisk-ident-${UUID.randomUUID()}"
}
