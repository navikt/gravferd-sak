package no.nav.gravferd.sak

import no.nav.gravferd.sak.fake.FakeAvstemmingService
import no.nav.gravferd.sak.fake.FakeClockProvider
import no.nav.gravferd.sak.fake.FakeFeatureToggleService
import no.nav.gravferd.sak.fake.FakeOppgaveService
import no.nav.gravferd.sak.fake.FakePdlService
import no.nav.gravferd.sak.fake.FakeSafService
import no.nav.gravferd.sak.fake.FakeSamhandlerService
import no.nav.gravferd.sak.fake.FakeSimuleringService
import no.nav.gravferd.sak.fake.FakeUtbetalingService
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Tag
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc

@SpringBootTest(classes = [Application::class])
@AutoConfigureMockMvc
@ActiveProfiles(
    "integrasjonstest",
    "mock-leader-client",
    "mock-clock-provider",
    "mock-feature-toggle",
    "mock-oppgave",
    "mock-pdl",
    "mock-saf",
    "mock-oppdrag",
)
@Tag("integration")
abstract class AbstractIntegrasjonstest {
    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    protected lateinit var fakeClockProvider: FakeClockProvider

    @Autowired
    protected lateinit var fakeFeatureToggleService: FakeFeatureToggleService

    @Autowired
    protected lateinit var fakeOppgaveService: FakeOppgaveService

    @Autowired
    protected lateinit var fakePdlService: FakePdlService

    @Autowired
    protected lateinit var fakeSafService: FakeSafService

    @Autowired
    protected lateinit var fakeUtbetalingService: FakeUtbetalingService

    @Autowired
    protected lateinit var fakeSimuleringService: FakeSimuleringService

    @Autowired
    protected lateinit var fakeAvstemmingService: FakeAvstemmingService

    @Autowired
    protected lateinit var fakeSamhandlerService: FakeSamhandlerService

    @AfterEach
    fun nullstillFakes() {
        fakeClockProvider.nullstill()
        fakeFeatureToggleService.nullstill()
        fakeOppgaveService.nullstill()
        fakePdlService.nullstill()
        fakeSafService.nullstill()
        fakeUtbetalingService.nullstill()
        fakeSimuleringService.nullstill()
        fakeAvstemmingService.nullstill()
        fakeSamhandlerService.nullstill()
    }
}
