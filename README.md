# FluentPipe

**Your German vocabulary companion on Telegram.**

FluentPipe turns words into illustrated vocabulary cards, shares them with your channel, and helps
you practise with quick quizzes.

**See it in action:** [Daily Deutsch on Telegram](https://t.me/daily_deutsch_group).

![Java](https://img.shields.io/badge/Java-powered-orange)
![Spring](https://img.shields.io/badge/Spring-Boot-6DB33F)
![Docker](https://img.shields.io/badge/Docker-ready-blue)
![Image](https://img.shields.io/badge/ghcr.io-antonsk98%2Ffluentpipe-blue)
![License](https://img.shields.io/badge/License-Apache%202.0-blue)

## Features

- **Build vocabulary:** Send a word or phrase to add its translation, definition and example to a card.
- **Share cards:** Preview and publish cards as images, or let the bot publish themed cards on a schedule.
- **Practise:** Answer quick quizzes that bring challenging words back more often.
- **Keep up:** Share articles from curated RSS feeds in your channel.
- **Pick up where you left off:** Cards and learning progress survive restarts.

## Commands

Only the configured owner can interact with the bot; everyone else is ignored.

| Command | Action |
| --- | --- |
| `/cancel` | Stop the current interaction. |
| Send a word or phrase | Analyze it and add it to your active card. |
| `/remove_term` | Remove a word from your active card. |
| `/active_word_card` | Show your active card. |
| `/preview_word_card` | Preview your card as images. |
| `/publish_word_card` | Confirm and publish your card. |
| `/purge_word_card` | Delete your unpublished card. |
| `/context` | Choose the meaning of a German word in a sentence. |
| `/translate` | Choose the German word for an English translation. |

Quizzes use your published cards and published AI-generated cards and need four words with examples.
Pick A–D to keep going or `/cancel` to stop; sessions also end after one minute of inactivity or a
restart. Answers prefer words of the same part of speech, falling back to other types when needed.

Each card entry has separate progress for each mode. Correct answers raise its level, mistakes lower
it, and a daily job lowers it after every 30 days without practice, including time offline. A review
resets the timer—even if a reduction is due before the next job. The maximum level means learned, but the
word can still appear.

Some translations may have more than one reasonable answer. Answered buttons are removed when
possible, but an old button may still work during a later quiz in the same mode.

## Quick start with Docker

You need Docker, a bot token from [@BotFather](https://t.me/BotFather), an OpenAI API key, and a
Telegram channel where the bot can post.

```bash
git clone https://github.com/AntonSk98/FluentPipe.git
cd FluentPipe
```

Create a `.env` file:

```bash
cat > .env <<'EOF'
SPRING_DATASOURCE_URL=jdbc:sqlite:/data/fluentpipe.db
SPRING_AI_OPENAI_API_KEY=<your OpenAI key>
TELEGRAM_BOT_TOKEN=<your bot token>
TELEGRAM_CHANNEL_ID=<your target channel>
TELEGRAM_OWNER_ID=<your numeric Telegram id>
EOF
```

Pull the image and start the bot:

```bash
docker pull ghcr.io/antonsk98/fluentpipe:latest
docker tag ghcr.io/antonsk98/fluentpipe:latest fluentpipe:latest
docker compose up -d
docker compose logs -f
```

The included Compose file reads `.env` and stores the database in a Docker volume. Keep secrets
in `.env`, which is git-ignored.

To build the image locally instead, install the JDK specified in `build.gradle` and run:

```bash
./gradlew bootJar
docker build -t fluentpipe:latest .
```

Useful commands:

```bash
docker compose stop          # stop, keep state
docker compose down          # remove container/network, keep the data volume
docker compose down -v       # also delete persisted state
```

> Run one instance per bot token; multiple pollers cause Telegram `409 Conflict` errors.

## Run locally

Install the JDK specified in `build.gradle`. Create `.env` as above, but use a SQLite path
accessible on your machine, then export it before starting:

```bash
set -a; . ./.env; set +a
./gradlew bootRun
```

Other tasks:

```bash
./gradlew test        # offline integration tests; no credentials or network required
./gradlew bootJar     # executable fat JAR in build/libs
./gradlew clean build
```

Tests use `src/test/resources/application.properties` and mock Telegram.

## Configuration

Set these required environment variables:

| Variable | Purpose |
| --- | --- |
| `SPRING_DATASOURCE_URL` | Database connection (SQLite) |
| `SPRING_AI_OPENAI_API_KEY` | OpenAI key for chat |
| `TELEGRAM_BOT_TOKEN` | Bot token from BotFather |
| `TELEGRAM_CHANNEL_ID` | Channel that receives cards |
| `TELEGRAM_OWNER_ID` | Numeric id of the only user allowed to command the bot |

Optional feature toggles (all enabled by default):

| Property | Effect |
| --- | --- |
| `fluentpipe.telegram.enabled=false` | Skip Telegram polling and client beans |
| `fluentpipe.news.enabled=false` | Skip RSS flows and bootstrapping |

Configure models, prompts, schedules and feeds in `application.yml`, or override them with Spring
environment variables.

`fluentpipe.timezone` sets the JVM timezone used by schedules and generated content.

## Under the hood

FluentPipe uses Spring Boot and Spring AI, Telegram long polling, SQLite with JPA and Flyway, and
Thymeleaf with openhtmltopdf and PDFBox for rendering. RSS feed history is kept in memory.

CI publishes `ghcr.io/antonsk98/fluentpipe:latest` from the `production` branch. The container runs
as a non-root user; mount `/data` and point the SQLite URL there to persist your cards.

## License

Copyright 2027 AntonSk98.

Licensed under the [Apache License, Version 2.0](LICENSE).
