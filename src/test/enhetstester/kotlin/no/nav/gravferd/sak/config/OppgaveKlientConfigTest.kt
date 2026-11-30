package no.nav.gravferd.sak.config

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import no.nav.familie.felles.klient.KlientTokenProvider
import no.nav.familie.felles.tokenklient.entraid.EntraIDClient
import no.nav.familie.felles.tokenklient.entraid.EntraIDRestClientFactory
import no.nav.familie.oppgave.config.OppgaveKlientAutoConfiguration
import no.nav.familie.oppgave.config.OppgaveKlientProperties
import no.nav.gravferd.sak.config.sikkerhet.KlientTokenConfig
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.client.RestClient
import java.net.URI
import no.nav.familie.oppgave.OppgaveHybridKlient as OppgaveKlient

class OppgaveKlientConfigTest {
    private val tokenSupplier = slot<() -> String?>()
    private val restClientFactory =
        mockk<EntraIDRestClientFactory> {
            every { lagHybridRestKlient(any(), capture(tokenSupplier)) } returns RestClient.create()
            every { lagOboRestKlient(any(), any()) } returns RestClient.create()
            every { lagMaskinTilMaskinRestKlient(any()) } returns RestClient.create()
        }
    private val runner =
        ApplicationContextRunner()
            .withInitializer(ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(OppgaveKlientAutoConfiguration::class.java))
            .withBean(EntraIDClient::class.java, { mockk<EntraIDClient>() })
            .withBean(
                "testRestClientFactory",
                EntraIDRestClientFactory::class.java,
                { restClientFactory },
                { it.isPrimary = true },
            )

    @Nested
    inner class OppgaveHybridKlient {
        @ParameterizedTest
        @CsvSource(
            "preprod, https://oppgave.intern.dev.nav.no, api://dev-fss.oppgavehandtering.oppgave/.default",
            "prod, https://oppgave.intern.nav.no, api://prod-fss.oppgavehandtering.oppgave/.default",
        )
        fun `bruker riktig URL og scope fra miljøprofilen`(
            profil: String,
            forventetUrl: String,
            forventetScope: String,
        ) {
            // Arrange
            val contextRunner =
                runner
                    .withUserConfiguration(KlientTokenConfig::class.java)
                    .withPropertyValues("spring.profiles.active=$profil")

            // Act
            contextRunner.run { context ->
                // Assert
                assertThat(context).hasNotFailed().hasSingleBean(OppgaveKlient::class.java)
                assertThat(context).hasSingleBean(KlientTokenProvider::class.java)
                val klient = context.getBean(OppgaveKlient::class.java)
                assertThat(klient.uriForLogging(42L)).isEqualTo(URI.create("$forventetUrl/api/v1/oppgaver/42"))
                verify(exactly = 1) { restClientFactory.lagHybridRestKlient(forventetScope, any()) }
            }
        }

        @Test
        fun `bruker test-URL og gyldig test-scope fra integrasjonstestprofilen`() {
            // Arrange
            val contextRunner =
                runner
                    .withUserConfiguration(KlientTokenConfig::class.java)
                    .withPropertyValues("spring.profiles.active=integrasjonstest")

            // Act
            contextRunner.run { context ->
                // Assert
                assertThat(context).hasNotFailed().hasSingleBean(OppgaveKlient::class.java)
                val properties = context.getBean(OppgaveKlientProperties::class.java)
                assertThat(properties.url).isEqualTo("http://localhost/oppgave/")
                assertThat(properties.scope).isEqualTo("api://test.test.oppgave/.default")
                assertThat(properties.scope).matches("api://[a-z0-9-]+\\.[a-z0-9-]+\\.[a-z0-9-]+/\\.default")
                val klient = context.getBean(OppgaveKlient::class.java)
                assertThat(klient.uriForLogging(42L)).isEqualTo(URI.create("http://localhost/oppgave/api/v1/oppgaver/42"))
                verify(exactly = 1) { restClientFactory.lagHybridRestKlient("api://test.test.oppgave/.default", any()) }
            }
        }

        @Test
        fun `kobler klientens tokenfunksjon til appens tokenprovider`() {
            // Arrange
            val contextRunner =
                runner
                    .withUserConfiguration(KlientTokenConfig::class.java)
                    .withPropertyValues("spring.profiles.active=integrasjonstest")
            val opprinneligContext = SecurityContextHolder.getContext()
            val jwt =
                Jwt
                    .withTokenValue("test-brukertoken")
                    .header("alg", "none")
                    .subject("test-bruker")
                    .build()

            try {
                SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext())

                // Act
                contextRunner.run { context ->
                    assertThat(context).hasNotFailed()
                    SecurityContextHolder.getContext().authentication = JwtAuthenticationToken(jwt)
                    val token = tokenSupplier.captured()

                    // Assert
                    assertThat(context).hasSingleBean(KlientTokenProvider::class.java)
                    assertThat(token).isEqualTo("test-brukertoken")
                }
            } finally {
                SecurityContextHolder.setContext(opprinneligContext)
            }
        }

        @Test
        fun `registrerer ikke hybridklient uten tokenprovider`() {
            // Arrange
            val contextRunner = runner.withPropertyValues("spring.profiles.active=integrasjonstest")

            // Act
            contextRunner.run { context ->
                // Assert
                assertThat(context).hasNotFailed().doesNotHaveBean(KlientTokenProvider::class.java)
                assertThat(context).doesNotHaveBean(OppgaveKlient::class.java)
                verify(exactly = 0) { restClientFactory.lagHybridRestKlient(any(), any()) }
            }
        }
    }
}
