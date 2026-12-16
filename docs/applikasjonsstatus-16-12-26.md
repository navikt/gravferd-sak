# gravferd-sak ved utviklingspausen

**16. desember 2026**

## Miljøstatus

`gravferd-sak`, `gravferd-sak-frontend` og `gravferd-prosessering` er stoppet manuelt i `dev-gcp` i Nais Console. Ingen av appene kjører i prod.

Automatisk deploy til dev for `gravferd-sak` og `gravferd-sak-frontend` er slått av.
Cloud SQL for `gravferd-sak` er slettet.
Valkey for `gravferd-sak-frontend` er slettet.

## Starte opp igjen i dev-gcp

1. **`gravferd-sak`:** Aktiver Cloud SQL igjen ved å fjerne kommentarene rundt `gcp.sqlInstances` i [`.nais/app-dev.yaml`](../.nais/app-dev.yaml). Aktiver deretter `deploy-dev` i [`.github/workflows/main.yaml`](../.github/workflows/main.yaml). Etter deploy, sjekk at databasen er tilgjengelig og at helsesjekkene er grønne.
2. **`gravferd-sak-frontend`:** Aktiver Valkey igjen ved å fjerne kommentarene rundt `valkey` i `.nais/app-dev.yaml`. Aktiver deretter `deploy-dev` i `.github/workflows/main.yaml`. Etter deploy, sjekk at `sessions` er tilgjengelig og at helsesjekkene er grønne.
3. **`gravferd-prosessering`:** Start appen i `dev-gcp` og sjekk at den når `gravferd-sak`.

## Hva som finnes i koden

| Område | Hva som finnes | Kilder |
|---|---|---|
| Backend | Én Maven-modul med Kotlin, Spring Boot 4 og Java 25. `inn` kaller `kjerne`, som eier grensesnittene `ut` implementerer. | [Arkitekturoversikt](../README.md#arkitektur), [repoets konvensjoner](../AGENTS.md) |
| API | Oppretter og henter fagsaker og behandlinger. Lister også behandlingene for en fagsak. | [Fagsak](../src/main/kotlin/no/nav/gravferd/sak/inn/rest/fagsak/FagsakController.kt), [behandling](../src/main/kotlin/no/nav/gravferd/sak/inn/rest/behandling/BehandlingController.kt) |
| Sikkerhet | Entra ID og rollemapping. Oppretting krever saksbehandlerrolle, lesing krever veilederrolle. Appen har konfigurasjon for tilgangsmaskinen. | [Spring-oppsett](../src/main/kotlin/no/nav/gravferd/sak/config/sikkerhet), [tilgangskontroll](../src/main/kotlin/no/nav/gravferd/sak/kjerne/tilgang) |
| Lagring | PostgreSQL og Flyway. Repoet har migreringer for prosessering, fagsak og behandling, og aktør og personident. | [Migreringer](../src/main/resources/db/migration), [databaseadaptere](../src/main/kotlin/no/nav/gravferd/sak/ut/db) |
| Prosessering | Spring-oppsett for prosesseringsbiblioteket. | [Prosesseringsoppsett](../src/main/kotlin/no/nav/gravferd/sak/config/ProsesseringInfoProviderConfig.kt) |
| Miljø og overvåking | Nais-manifestet for dev har ledervalg, helsesjekker, Prometheus og automatisk instrumentering. | [Dev-manifestet](../.nais/app-dev.yaml), [felles Spring-innstillinger](../src/main/resources/application.yaml) |
| Tester | Enhetstester for blant annet controllere, klientadaptere og arkitektur, og integrasjonstester for sikkerhetsoppsett og lagring. | [Tester](../src/test) |

Behandlingstjenesten sjekker at fagsaken finnes før den oppretter en behandling. Behandlingsmodellen består av ID, referanse til fagsaken og metadata.

## Klienter

Adapterne bruker `familie-felles`. [Enhetstestene](../src/test/enhetstester/kotlin/no/nav/gravferd/sak/ut/rest) dekker blant annet mapping og feilhåndtering.

| Integrasjon | Operasjoner som finnes i koden |
|---|---|
| [PDL](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/pdl/DefaultPdlService.kt) | Hent navn, fødselsdato og dødsdato. |
| [SAF](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/saf/DefaultSafService.kt) | List journalposter for en bruker, hent én journalpost og hent dokument. |
| [Oppgave](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/oppgave/DefaultOppgaveService.kt) | Opprett, hent og ferdigstill oppgave. |
| [Utbetaling](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/oppdrag/DefaultUtbetalingService.kt) | Iverksett oppdrag, hent status og opprett manuell kvittering. |
| [Simulering](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/oppdrag/DefaultSimuleringService.kt) | Simuler et oppdrag. |
| [Samhandler](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/oppdrag/DefaultSamhandlerService.kt) | Slå opp samhandler med organisasjonsnummer eller TSS-nummer. |
| [Avstemming](../src/main/kotlin/no/nav/gravferd/sak/ut/rest/oppdrag/DefaultAvstemmingService.kt) | Kjør grensesnittavstemming, send start, data og slutt for konsistensavstemming, og hent siste oppdrag. |
