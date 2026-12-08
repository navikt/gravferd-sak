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
import org.springframework.dao.OptimisticLockingFailureException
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

    @Nested
    inner class Oppdater {
        @Test
        fun `deaktiverer gammel personident og lagrer en ny aktiv for aktøren`() {
            // Arrange
            val aktørId = opprettAktør()
            val opprinneligPersonident = personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)
            val nyttTidspunkt = STANDARDTIDSPUNKT.plusDays(1)
            val gjelderTil = nyttTidspunkt
            fakeClockProvider.settTid(nyttTidspunkt)

            // Act
            val oppdatertPersonident = personidentRepository.oppdater(opprinneligPersonident.copy(aktiv = false, gjelderTil = gjelderTil))
            val hentet = personidentRepository.hent(opprinneligPersonident.fødselsnummer)
            val nyAktiv = personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)
            val lagretEtterNyAktiv = personidentRepository.hent(opprinneligPersonident.fødselsnummer)
            val lagretNyAktiv = personidentRepository.hent(nyAktiv.fødselsnummer)

            // Assert
            assertThat(oppdatertPersonident.fødselsnummer).isEqualTo(opprinneligPersonident.fødselsnummer)
            assertThat(oppdatertPersonident.aktørId).isEqualTo(opprinneligPersonident.aktørId)
            assertThat(oppdatertPersonident.aktiv).isFalse()
            assertThat(oppdatertPersonident.gjelderTil).isEqualTo(gjelderTil)
            assertThat(oppdatertPersonident.metadata.versjon).isEqualTo(opprinneligPersonident.metadata.versjon + 1)
            assertThat(oppdatertPersonident.metadata.opprettetAv).isEqualTo(opprinneligPersonident.metadata.opprettetAv)
            assertThat(oppdatertPersonident.metadata.opprettetTidspunkt).isEqualTo(opprinneligPersonident.metadata.opprettetTidspunkt)
            assertThat(oppdatertPersonident.metadata.endretTidspunkt).isEqualTo(nyttTidspunkt)
            assertThat(hentet).isEqualTo(oppdatertPersonident)
            assertThat(lagretEtterNyAktiv).isEqualTo(oppdatertPersonident)
            assertThat(lagretNyAktiv?.aktørId).isEqualTo(aktørId)
            assertThat(lagretNyAktiv?.aktiv).isTrue()
            assertThat(lagretNyAktiv?.gjelderTil).isNull()
        }

        @Test
        fun `kaster feil ved utdatert versjon uten å endre lagret personident`() {
            // Arrange
            val aktørId = opprettAktør()
            val opprinnelig = personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)
            val gjeldende = personidentRepository.oppdater(opprinnelig.copy(aktiv = false))

            // Act
            val feil = catchThrowable { personidentRepository.oppdater(opprinnelig.copy(gjelderTil = STANDARDTIDSPUNKT)) }
            val hentet = personidentRepository.hent(opprinnelig.fødselsnummer)

            // Assert
            assertThat(feil).isInstanceOf(OptimisticLockingFailureException::class.java)
            assertThat(hentet).isEqualTo(gjeldende)
        }
    }

    @Nested
    inner class HentForAktør {
        @Test
        fun `gir alle personidentene for aktøren`() {
            // Arrange
            val aktørId = opprettAktør()
            val annenAktørId = opprettAktør()
            val aktiv = personidentRepository.opprett(nyIdent(), aktørId, aktiv = true, gjelderTil = null)
            val historiskFørste =
                personidentRepository.opprett(
                    nyIdent(),
                    aktørId,
                    aktiv = false,
                    gjelderTil = STANDARDTIDSPUNKT.minusMonths(2),
                )
            val historiskAndre =
                personidentRepository.opprett(
                    nyIdent(),
                    aktørId,
                    aktiv = false,
                    gjelderTil = STANDARDTIDSPUNKT.minusMonths(1),
                )
            personidentRepository.opprett(nyIdent(), annenAktørId, aktiv = true, gjelderTil = null)

            // Act
            val personidenter = personidentRepository.hentForAktør(aktørId)

            // Assert
            assertThat(personidenter).containsExactlyInAnyOrder(aktiv, historiskFørste, historiskAndre)
        }

        @Test
        fun `gir tom liste når aktøren ikke har personidenter`() {
            // Arrange
            val aktørId = opprettAktør()

            // Act
            val personidenter = personidentRepository.hentForAktør(aktørId)

            // Assert
            assertThat(personidenter).isEmpty()
        }
    }

    private fun opprettAktør(): String = nyAktørId().also(aktørRepository::opprett)

    private fun nyAktørId() = "syntetisk-aktor-${UUID.randomUUID()}"

    private fun nyIdent() = "syntetisk-ident-${UUID.randomUUID()}"
}
