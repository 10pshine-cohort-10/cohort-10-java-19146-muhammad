## Welcome to Contacts by mshirazkamran
## I am making this repo as a project for the 10 Pearls shine internship progam

### my github: https://github.com/mshirazkamran
### my portfolio: https://mshiraz.com

## What it is
The React frontend of the contact management system: React 19, Vite and Tailwind CSS.

## Run it
You need Node.js 22.12 or newer, and the backend has to be running (see `contacts-backend/README.md`).

1. `npm install`
2. `npm run dev`, then open http://localhost:5173

If the backend is not on http://localhost:8080, copy `.env.example` to `.env.local` and change the address.

| Command | What it does |
|---|---|
| `npm test` | Runs the tests |
| `npm run test:coverage` | Same, and writes the coverage for SonarQube |
| `npm run lint` | Checks the code style |
| `npm run build` | Makes the production build in `dist` |
