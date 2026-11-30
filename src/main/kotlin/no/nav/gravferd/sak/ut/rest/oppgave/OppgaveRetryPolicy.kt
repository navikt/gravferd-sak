package no.nav.gravferd.sak.ut.rest.oppgave

import no.nav.familie.oppgave.OppgaveException
import no.nav.familie.oppgave.OppgaveFeiltype
import org.springframework.core.retry.RetryPolicy
import java.time.Duration
import java.util.function.Predicate

val skalForsøkePåNytt =
    Predicate<Throwable> { feil ->
        feil is OppgaveException &&
            feil.feiltype == OppgaveFeiltype.HTTP &&
            feil.httpStatus?.let { it in 500..599 } == true
    }
val oppgaveRetryPolicy =
    RetryPolicy
        .builder()
        .maxRetries(2)
        .delay(Duration.ofMillis(200))
        .multiplier(2.0)
        .jitter(Duration.ofMillis(50))
        .maxDelay(Duration.ofSeconds(2))
        .predicate(skalForsøkePåNytt)
        .build()
