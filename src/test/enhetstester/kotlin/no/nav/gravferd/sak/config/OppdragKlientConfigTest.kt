package no.nav.gravferd.sak.config

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import no.nav.familie.felles.tokenklient.entraid.EntraIDClient
import no.nav.familie.felles.tokenklient.entraid.EntraIDRestClientFactory
import no.nav.familie.oppdragklient.AvstemmingMaskinKlient
import no.nav.familie.oppdragklient.OppdragHybridKlient
import no.nav.familie.oppdragklient.SimuleringHybridKlient
import no.nav.familie.oppdragklient.config.OppdragKlientAutoConfiguration
import no.nav.familie.oppdragklient.config.OppdragKlientProperties
import no.nav.familie.oppdragklient.samhandler.SamhandlerHybridKlient
import no.nav.gravferd.sak.config.sikkerhet.KlientTokenConfig
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.web.client.RestClient

class OppdragKlientConfigTest {
    private val restClientFactory =
        mockk<EntraIDRestClientFactory> {
            every { lagHybridRestKlient(any(), any()) } returns RestClient.create()
            every { lagOboRestKlient(any(), any()) } returns RestClient.create()
            every { lagMaskinTilMaskinRestKlient(any()) } returns RestClient.create()
        }
    private val runner =
        ApplicationContextRunner()
            .withInitializer(ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(OppdragKlientAutoConfiguration::class.java))
            .withUserConfiguration(KlientTokenConfig::class.java)
            .withBean(EntraIDClient::class.java, { mockk<EntraIDClient>() })
            .withBean(
                "testRestClientFactory",
                EntraIDRestClientFactory::class.java,
                { restClientFactory },
                { it.isPrimary = true },
            )

    @ParameterizedTest
    @CsvSource(
        "preprod, api://dev-gcp.teamfamilie.familie-oppdrag-backend/.default",
        "prod, api://prod-gcp.teamfamilie.familie-oppdrag-backend/.default",
    )
    fun `registrerer alle klientene med ITGS og scope fra miljøprofilen`(
        profil: String,
        forventetScope: String,
    ) {
        // Arrange
        val contextRunner = runner.withPropertyValues("spring.profiles.active=$profil")

        // Act
        contextRunner.run { context ->
            // Assert
            assertThat(context)
                .hasNotFailed()
                .hasSingleBean(OppdragHybridKlient::class.java)
                .hasSingleBean(SimuleringHybridKlient::class.java)
                .hasSingleBean(AvstemmingMaskinKlient::class.java)
                .hasSingleBean(SamhandlerHybridKlient::class.java)
            val properties = context.getBean(OppdragKlientProperties::class.java)
            assertThat(properties.fagsystem).isEqualTo("ITGS")
            assertThat(properties.url).isNull()
            verify(exactly = 3) { restClientFactory.lagHybridRestKlient(forventetScope, any()) }
            verify(exactly = 1) { restClientFactory.lagMaskinTilMaskinRestKlient(forventetScope) }
        }
    }

    @Test
    fun `bruker test-URL og test-scope fra integrasjonstestprofilen`() {
        // Arrange
        val contextRunner = runner.withPropertyValues("spring.profiles.active=integrasjonstest")

        // Act
        contextRunner.run { context ->
            // Assert
            assertThat(context).hasNotFailed()
            val properties = context.getBean(OppdragKlientProperties::class.java)
            assertThat(properties.url).isEqualTo("http://localhost/oppdrag")
            assertThat(properties.scope).isEqualTo("api://test.test.oppdrag/.default")
        }
    }
}
