## Welcome to Contacts by mshirazkamran
## I am making this repo as a project for the 10 Pearls shine internship progam

### my github: https://github.com/mshirazkamran
### my portfolio: https://mshiraz.com

## What it is
The backend of a contact management system: Java 25, Spring Boot, PostgreSQL and JWT logins.

## Run it
You need Java 25 and Docker.

1. Copy `.env.example` to `.env`. Set `DB_PASSWORD`, and set `JWT_SECRET` to the output of `openssl rand -base64 48`
2. `docker compose up -d` starts the database
3. `./gradlew bootRun` starts the API on http://localhost:8080. The tables are created on the first start

Run the tests with `./gradlew test`. They use an in-memory database, so Docker is not needed for them.

## API
Everything except register and login needs the header `Authorization: Bearer <token>`.

| Method | Path | What it does |
|---|---|---|
| POST | `/api/auth/register` | Create an account with an email or a phone number |
| POST | `/api/auth/login` | Log in |
| POST | `/api/auth/logout` | Log out, the token stops working |
| GET | `/api/users/me` | Your profile |
| PUT | `/api/users/me/password` | Change the password, logs out all other devices |
| GET | `/api/contacts?search=&page=&size=` | List and search contacts |
| POST | `/api/contacts` | Add a contact |
| GET, PUT, DELETE | `/api/contacts/{id}` | View, change or delete a contact |
| GET | `/api/contacts/export` | Download all contacts as CSV |
| POST | `/api/contacts/import` | Upload a CSV, as the form field `file` |

## CSV format
The columns are the ones Google Contacts uses: `First Name`, `Last Name`, `Organization Title`, `E-mail 1 - Label`,
`E-mail 1 - Value`, `Phone 1 - Label`, `Phone 1 - Value`, then `E-mail 2 - Label` and so on. Other columns are ignored.

- a file can have 2000 contacts and 2 MB
- rows with mistakes are skipped and listed, the others are saved
- contacts you already have (same name, emails and phones) are skipped

## SonarQube
It checks the code of both apps for bugs, security problems and messy code. The settings are in
`sonar-project.properties` in the main folder.

First time only:

1. `docker compose --profile sonar up -d sonarqube`, it needs a minute or two and about 2 GB of memory
2. Open http://localhost:9000, log in with `admin` / `admin` and choose a new password
3. Under My Account > Security, generate a token of the type "Global Analysis Token" and put it in `.env` as `SONAR_TOKEN`

For every scan:

1. `./gradlew test sonarLibs` here, and `npm run test:coverage` in `contacts-frontend`
2. `docker compose --profile sonar run --rm sonar-scanner` here
3. See the result on http://localhost:9000/dashboard?id=contacts

New projects start with the small rule set "Sonar way core". For the strict one, open Project Settings > Quality Profiles
and choose "Sonar way comprehensive" for Java and JavaScript.

`docker compose --profile sonar stop sonarqube` stops it, the results are kept.
