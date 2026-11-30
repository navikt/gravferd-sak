package no.nav.gravferd.sak.config.sikkerhet

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.security.core.context.SecurityContextHolder

class KlientTokenConfigTest {
    private val klientTokenProvider = KlientTokenConfig().klientTokenProvider()

    @AfterEach
    fun ryddOpp() {
        SecurityContextHolder.clearContext()
    }

    @Nested
    inner class KlientTokenProvider {
        @Test
        fun `gir token fra innlogget bruker`() {
            // Arrange
            settSecurityHolderContext()

            // Act
            val token = klientTokenProvider.hentToken()

            // Assert
            assertThat(token).isEqualTo("test-token")
        }

        @Test
        fun `gir null uten innlogget bruker`() {
            // Arrange
            SecurityContextHolder.clearContext()

            // Act
            val token = klientTokenProvider.hentToken()

            // Assert
            assertThat(token).isNull()
        }
    }
}
