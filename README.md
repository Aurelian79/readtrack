# ReadTrack AI

A full-stack personal reading tracker with AI-powered insights, built with Spring Boot 4 and React.

## Features

- **Authentication** — Local email/password + Google OAuth2 with JWT access tokens and refresh token rotation
- **PDF Upload & Reader** — Upload PDFs with automatic metadata extraction; read books in-browser via PDF.js with page tracking, zoom, and bookmarks
- **Reading Sessions** — Start, pause, resume, and close sessions with real-time page tracking; quick log with natural language ("read 20 pages")
- **Library Management** — Track reading status, ratings, and favorites across your collection
- **Analytics Dashboard** — Yearly heatmap, reading streaks, genre breakdown, and a Spotify Wrapped-style year summary
- **Reading Goals** — Set yearly targets for books, pages, and minutes with progress tracking
- **AI Insights** — Reading profile analysis, personalized recommendations, and library summaries powered by Google Gemini via Spring AI (with rule-based fallbacks)
- **REST API** — Full CRUD with SpringDoc/Swagger documentation at `/swagger-ui.html`

## Tech Stack

| Layer    | Technology |
|----------|----------------------------------------------------------------|
| Backend  | Spring Boot 4.1, Java 21, Spring Security, Spring AI           |
| Database | PostgreSQL, Flyway migrations, Spring Data JPA                 |
| Auth     | JWT (jjwt), OAuth2 (Google), HttpOnly refresh cookies          |
| PDF      | PDFBox (server metadata extraction), PDF.js (client rendering) |
| Frontend | React 18, Vite 5, Lucide React icons                           |
| Build    | Maven (wrapper included), npm                                  |
|----------|----------------------------------------------------------------| 

## Prerequisites

- Java 21+
- PostgreSQL 15+
- Node.js 18+
- A Google Cloud project (for OAuth2 and Gemini API — optional, app falls back to rule-based AI)

## Setup

### Backend

```bash
# Create the database
createdb readtrack

# Set environment variables (or edit application.properties)
export DB_URL=jdbc:postgresql://localhost:5432/readtrack
export DB_USERNAME=your_db_user
export DB_PASSWORD=your_db_password
export JWT_SECRET=your-random-secret-at-least-32-chars
export GOOGLE_CLIENT_ID=your-google-client-id
export GOOGLE_CLIENT_SECRET=your-google-client-secret
export GEMINI_API_KEY=your-gemini-api-key

# Run
./mvnw spring-boot:run
```

The backend starts on `http://localhost:8080`.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173`.

## Environment Variables

| Variable | Required | Description |
|----------|----------|-------------|
| `DB_URL` | Yes | PostgreSQL connection URL |
| `DB_USERNAME` | Yes | Database username |
| `DB_PASSWORD` | Yes | Database password |
| `JWT_SECRET` | Yes | Secret key for JWT signing (HS256) |
| `GOOGLE_CLIENT_ID` | No | Google OAuth2 client ID |
| `GOOGLE_CLIENT_SECRET` | No | Google OAuth2 client secret |
| `GEMINI_API_KEY` | No | Google Gemini API key for AI features |
| `CORS_ALLOWED_ORIGINS` | No | Comma-separated allowed origins (default: `http://localhost:5173`) |

## Project Structure

```
book/
├── src/main/java/com/readtrack/
│   ├── auth/          # JWT, OAuth2, login/register
│   ├── user/          # User entity and profile
│   ├── book/          # Book CRUD, PDF upload, library management
│   ├── reading/       # Reading sessions, progress tracking
│   ├── goal/          # Yearly reading goals
│   ├── ai/            # Gemini integration, insights, recommendations
│   ├── analytics/     # Dashboard stats, heatmap, Wrapped summary
│   └── common/        # Security config, exception handling, utilities
├── src/main/resources/db/migration/  # Flyway SQL migrations
├── frontend/
│   └── src/
│       ├── components/   # Shared UI components
│       ├── pages/        # Dashboard, Library, Reader, Sessions, Goals, AI
│       ├── ReaderApp.jsx # Main app shell with auth and routing
│       └── api.js        # API client with token management
└── uploads/books/      # PDF file storage (git-tracked)
```


