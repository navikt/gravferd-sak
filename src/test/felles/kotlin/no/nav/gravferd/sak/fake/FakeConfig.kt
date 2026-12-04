package no.nav.gravferd.sak.fake

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile

@Configuration
class FakeConfig {
    @Bean
    @Primary
    @Profile("mock-leader-client")
    fun fakeLeaderService(): FakeLeaderService = FakeLeaderService()

    @Bean
    @Primary
    @Profile("mock-clock-provider")
    fun fakeClockProvider(): FakeClockProvider = FakeClockProvider()

    @Bean
    @Primary
    @Profile("mock-feature-toggle")
    fun fakeFeatureToggleService(): FakeFeatureToggleService = FakeFeatureToggleService()

    @Bean
    @Primary
    @Profile("mock-oppgave")
    fun fakeOppgaveService(): FakeOppgaveService = FakeOppgaveService()

    @Bean
    @Primary
    @Profile("mock-pdl")
    fun fakePdlService(): FakePdlService = FakePdlService()

    @Bean
    @Primary
    @Profile("mock-saf")
    fun fakeSafService(): FakeSafService = FakeSafService()
}
