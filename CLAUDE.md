# Job Match Scanner

## What this is
A personal side project. Once a day it pulls new job postings from public job-board APIs, removes obvious misses with cheap rule-based filters, has the Claude API score the remaining postings against my profile, and emails me a short ranked digest. A small local React UI lets me change settings, the company watchlist, and my profile without editing config files.

It runs locally on my Mac with Docker Compose. There is no cloud deployment, no auth, and only one user.

## Why I'm building it
1. It's useful during my job search right now.
2. It closes three resume gaps, which are my learning focus: **LLM integration** (Claude API with structured output), **Docker** (my own Dockerfile and Compose setup), and **GitHub Actions** (CI).
3. I have to be able to explain every part of it in an interview, especially those three areas.

## How we work: ask before every task (core rule)
Before starting any build step, and before any significant task within a step, stop and ask me:

> **"Do you want me to implement this and you review, or do you want to implement it yourself?"**

Wait for my answer. Never assume the answer from an earlier step.

- **If I choose "you implement, I review":**
  1. Briefly explain the design and the files you'll touch.
  2. Implement the change in small, reviewable pieces.
  3. Walk me through what you wrote, calling out anything non-obvious.
  4. Wait for my approval before moving on.
- **If I choose "I implement":**
  1. Explain the concepts I need and outline the approach.
  2. Point me to the right classes and docs, and let me write the code.
  3. Don't write the code for me. Answer questions, give hints when I'm stuck, and review what I wrote when I ask.
- **For Docker, GitHub Actions, and the Claude API integration**, mention when asking that these are my learning focus areas, so I can make a deliberate choice. Whoever implements them, explain them line by line.

Other rules:
- Work one build step at a time and don't skip ahead.
- When there's a real design choice, give me the options and trade-offs and let me decide. Then offer to write a short ADR in `docs/adr/`.
- Don't add things outside the plan (Kafka, Redis, Kubernetes, auth, microservices, etc.). If you think something is needed, say why and ask first.
- Push back if something I ask for is a bad idea.

## Tests
Tests aren't a focus for now, and I don't want to write them myself.
- Keep a small set of unit tests for the logic that's easy to get wrong: the normalizers, the filters, and parsing and validating Claude's JSON. Those tests also give CI something real to run.
- Follow the ask-first rule above before writing any tests.
- Integration tests (Testcontainers, WireMock) are deferred until I bring them up.

## About me / environment
- 10 years of Java/Spring Boot experience (Spring Data JPA, MySQL/PostgreSQL, Liquibase), Angular 17+, some React. My React is lighter, so explain React and TanStack Query patterns a bit more.
- New to: writing my own Dockerfiles and Compose files, GitHub Actions, and calling LLM APIs. Explain these as we go.
- Mac with Apple silicon (arm64), zsh, Homebrew, Docker Desktop. Use images that support arm64 (official Postgres and Eclipse Temurin do).
- No scripting languages (Python, Bash). Keep tooling in Java/Maven, and use plain shell commands only.

## Stack
- **Backend:** Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL, Liquibase, Spring Mail, `@Scheduled`.
- **HTTP:** Spring `RestClient` for job boards. For Claude, either the official Anthropic Java SDK or `RestClient` (ADR).
- **Frontend:** React + TypeScript with Vite, TanStack Query, React Router, plain CSS.
- **Local dev:** Docker Compose (app + Postgres).
- **Testing:** JUnit 5 and Mockito, for unit tests only.
- **CI:** GitHub Actions. On every push, build the app, run the unit tests, and build the Docker image.
- **Build tool:** Maven.

## Pipeline
1. **Fetch**
   - Greenhouse, Lever, and Ashby public job-board APIs for watchlist companies.
   - One discovery API (Adzuna or JSearch). Check current terms and free-tier limits before choosing. Filter to the last 3 days and remote US.
   - Never scrape LinkedIn, Indeed, or any site without a public API.
2. **Normalize** each posting into one `Job` record with these fields: source, externalId, company, title, location, remote flag, payMin, payMax, postedAt, url, description.
3. **Store and dedupe** in Postgres:
   - Unique key on (source, externalId).
   - Also match on company + normalized title to catch reposts.
4. **Cheap filters** in plain Java (no AI). All of them are configurable from settings:
   - Posted within the last 72 hours. The longer window covers days when the Mac was asleep.
   - Title contains a seniority keyword (default: senior, staff, principal) and doesn't contain an excluded word (default: manager, director).
   - Description mentions Java or C#, and also React or Angular.
   - Location is remote US or Colorado, and isn't on the excluded-locations list.
   - Pay passes if the top of the posted range is above the floor (default $170k) or if no range is posted.
5. **Claude fit check**, run only on jobs that passed the filters:
   - The prompt is my profile text plus the posting.
   - The output is structured JSON: `score` (0–100), `fit` (one sentence), `watch` (one sentence), and `excludeReason` (nullable).
   - Parse the JSON into a Java record and validate it. On invalid output, retry once, then mark the job `NEEDS_REVIEW`.
   - Cache results by job id so the same job is never scored twice.
   - Enforce a configurable daily cap on API calls, and use a small, cheap model.
   - If the API is down, still send the digest, with unscored jobs marked as unscored.
6. **Email digest** via Spring Mail (Gmail SMTP with an app password).
   - Include the top 5 jobs, ranked. For each: company, title, location, pay, posted date, link, fit, and watch.
   - Mark the jobs as sent so they never repeat.
7. **Schedule** with `@Scheduled` at a configurable time, plus a `POST /api/runs` endpoint to run now.

## React UI (part of the MVP, kept simple)
- **Settings:** keywords, excluded words, locations, pay floor, email address, and run time.
- **Watchlist:** add or remove companies, with board type (Greenhouse/Lever/Ashby) and board slug.
- **Profile:** a text area for the profile that Claude scores against.
- **Results:** recent jobs with score, fit, watch, and status (new, sent, dismissed), plus a "Run now" button.

Backend support for the UI: settings tables, a handful of REST endpoints, and CORS for the Vite dev server.

## Build order
Ask the "you or me?" question at the start of each step, and before each significant task within it.

1. **Foundation (Docker focus):** Spring Boot project, Dockerfile, Docker Compose with Postgres, and a Liquibase changelog for the `job` table.
2. **CI early (GitHub Actions focus):** a workflow that builds the app and the Docker image on every push. Grow it as tests are added.
3. **First source:** a Greenhouse client for one company. Normalize, save, and dedupe.
4. **More sources:** Lever, then Ashby, then the discovery API.
5. **Filters:** one rule class per filter.
6. **Email:** a digest template and Spring Mail, sent to myself.
7. **Claude scoring (LLM focus):** prompt, structured output, validation, caching, daily cap, and fallback.
8. **Settings** stored in the database, plus REST endpoints.
9. **React UI:** settings, watchlist, profile, and results pages, plus Run now.
10. **README and ADRs.**

**Definition of done for each step:**
- It's built and working.
- I can explain it out loud in two minutes.

Before marking a step done, offer a quick explain-it-back check. It's required for the three focus areas.

## ADR candidates
- Running cheap filters before the LLM, for cost and speed.
- Structured output and validation, including what happens on bad JSON or an API failure.
- Dedupe strategy: ids vs. normalized company + title.
- Anthropic Java SDK vs. plain `RestClient`.
- Settings stored in the database vs. a config file.

## Secrets and privacy
- API keys and the Gmail app password go in `.env`, which is git-ignored. Commit a `.env.example` with placeholder values.
- In GitHub Actions, use repository secrets only if a workflow truly needs them. CI shouldn't call the real Claude API.
- Never commit secrets or my real profile. The repo ships `sample-profile.md`, and my real profile stays local and git-ignored.
- Don't log full API keys or email credentials.

## Out of scope for the MVP
User accounts and auth, cloud deployment, scraping, multiple users, and integration tests.

Possible later additions: Testcontainers integration tests, an AWS scheduled task with SES, thumbs up/down feedback in the prompt, and a weekly trends summary.

## Conventions
- Package by feature (`job`, `source`, `filter`, `scoring`, `digest`, `settings`), not by layer.
- Use Java records for DTOs and API responses. Use constructor injection. Don't use Lombok unless I ask.
- Every schema change goes through a Liquibase changeset. Never use `ddl-auto=update`.
- Make small, focused commits with descriptive messages. Remind me to push at the end of each session.
