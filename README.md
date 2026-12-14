# GITOTG
Tired of using Excel sheets to analyze your Golf game, GIOTG is the solution plus it supports short game training.

## Features
### Import and Export
The app gives your all your data.
- Export all your data as CSV
- Import as CSV
  - Played Rounds
  - Handicap
  - Short Game Index

### Login
- With a Google or Github.
- The app itself stores only the userId nothing else, no tracking, no adds.

### Cockpit
- Overview of the players current abilities
- Export all your data as csv files.

<img src="screenshots/Screenshot_20261207_164007.png" width="210">

### Metrics
A lot of golf metrics to analyze the players game:
- Handicap
- Eclectic
- Lost Balls
- Double Bogey Plus
- Bogey Plus
- Played Games
- Consistency

<img src="screenshots/Screenshot_20261207_164113.png" width="210">

### Timeline
Shows all events in chronological order. Here you can also delete specific events.

<img src="screenshots/Screenshot_20261207_164304.png" width="210">

### Handicap
Visualize your handicap journey. The player can add new handicap entries here and the player can upload a csv file with handicap data.

<img src="screenshots/Screenshot_20261207_164344.png" width="210">

### Analyzer
Analyze the data to find out the players weaknesses. So you can focus on it in your training.

<img src="screenshots/Screenshot_20261207_164911.png" width="210">

### Short Game
Based on Dave Pelz short game practice you can train and track your short game excercises.


## Building
![Made with AI Logo](src/main/resources/static/images/made-with-ai.jpg)
**Recommended:** Use [Apache Maven Daemon (mvnd)](https://github.com/apache/maven-mvnd) for much faster builds (especially incremental ones).

```bash
mvn clean install
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8080
```
## Deployment
Start app with config
```bash
java -jar target/gitotg-0.5.0-SNAPSHOT.jar --spring.profiles.active=local
```

## Testing / Local run
- Set credentials (environment variables)
    - Google OAuth2: `CLIENT_ID`, `CLIENT_SECRET`
    - GitHub OAuth2: `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET`
- Create a GitHub OAuth App (Settings → Developer settings → OAuth Apps):
    - Homepage URL: e.g. `http://localhost:8080`
    - Authorization callback URL: `http://localhost:8080/login/oauth2/code/github`
- Login paths: `/oauth2/authorization/google`, `/oauth2/authorization/github`
- Note: Google and GitHub users are separate identities (different user ids). Data is not merged across providers.
- Run locally: `mvnd spring-boot:run -Dspring-boot.run.arguments=--server.port=8080` (or use `mvn`)

## CSV Export / Import
- Export: GET `/api/handicap/export` and `/api/sgi/export` (downloads CSV for current user).
- Import: POST `/api/handicap/import`, `/api/sgi/import` with multipart file (replaces all existing records for the current user; max file size 500KB / 420 lines).
- UI: File upload forms with AJAX on Handicap and Short Game Index pages.
- CSV format matches export
