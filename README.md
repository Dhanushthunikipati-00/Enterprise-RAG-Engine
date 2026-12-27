# Enterprise RAG Engine

[![Enterprise RAG Engine CI](https://github.com/Dhanushthunikipati-00/Enterprise-RAG-Engine/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Dhanushthunikipati-00/Enterprise-RAG-Engine/actions/workflows/ci.yml)
Search your uploaded documents by meaning, ask questions in plain English, and check the source file behind an answer. The application uses Spring Boot and React, with PostgreSQL and pgvector for retrieval and Ollama for local inference.

## Try a question

Save the following sample as `Workshop_Guide.txt` and upload it through **Upload Documents**.

```text
1. The workshop venue is Cedar Hall.
2. The registration fee is 450 rupees.
3. The instructor is Mira Rao.
4. The coding session uses Java.
5. The lunch break lasts 40 minutes.
```

## Application Screenshots

### Dashboard

Overview of uploaded documents, stored chunks, file formats,
and recent uploads.

![Dashboard](screenshots/dashboard.png)

### Document Management

| Upload Documents | My Documents |
|:---:|:---:|
| ![Upload](screenshots/upload.png) | ![Documents](screenshots/documents.png) |

### Semantic Search

Search uploaded documents by meaning and explore relevant
passages with similarity scores.

![Semantic Search](screenshots/search.png)

### AI Assistant

Ask natural language questions and retrieve answers
with document source references.

![AI Assistant](screenshots/chat.png)

### Authentication

| Login | Registration |
|:---:|:---:|
| ![Login](screenshots/login.png) | ![Register](screenshots/register.png) |

### User Profile

![Profile](screenshots/profile.png)

Search for **registration fee** in **Semantic Search** to inspect the matching text. Then open **AI Assistant** and ask each question separately.

| Question | Expected behavior |
| --- | --- |
| What is the registration fee? | Return 450 rupees and cite the guide. |
| Who is the instructor? | Return Mira Rao. |
| How long does the lunch break last? | Return 40 minutes. |
| What is the workshop date? | Report that the information is unavailable. |

The guide contains a venue but gives no date. A response naming Cedar Hall for the date question is a failed check, even if it cites the correct file.

### Try a resume

Upload the [sample resume](tests/fixtures/sample-resume.pdf) and ask **Which projects have they completed?**
The assistant should list Campus Library Portal and City Bus Tracker, cite the resume,
and exclude Plant Monitor because it is marked as in progress. The resume does not
explicitly confirm completion, so the assistant identifies these as listed projects.

For best results, use a text-based PDF with a Projects heading and one title per line.
For older uploads where line breaks were lost, the app checks each suggested title
against the stored project section. If the layout is unclear, re-uploading the original
after removing the older copy can restore line boundaries. Keep a copy of the PDF first.

## How it works

```mermaid
flowchart TD
    UI[React workspace] --> API[Spring Boot API]
    API -->|Upload| T[Extract text and split into chunks]
    T --> E[Ollama embeddings]
    E --> DB[(PostgreSQL and pgvector)]
    API -->|Search or ask| R[Retrieve registered chunks for the signed-in user]
    DB --> R
    R -->|Search| S[Ranked excerpts and similarity scores]
    R -->|Question| A[Direct extraction or local model]
    A --> V[Answer with source names or unavailable response]
```

- **Accounts** use Spring Security and JWT authentication.
- **Uploads** accept TXT, DOCX and text-based PDF files up to 10 MB each. The service checks file hashes to detect duplicate uploads for the same account.
- **Retrieval** filters by owner and registered document IDs. It combines vector similarity and keyword overlap to rank results.
- **Question answering** splits compound questions into parts. For some simple questions it extracts a matching phrase directly. Otherwise it asks the local model to select a quote and checks the result against the retrieved text.
- **Document management** lists the user's files and removes associated vector chunks when a document is deleted.

## Run locally on Windows

Use PowerShell. Install Git, a JDK compatible with [pom.xml](pom.xml), Node.js with npm, Docker with Compose, and Ollama. The repository includes the Maven wrapper.

### 1. Clone the project

```powershell
git clone https://github.com/Dhanushthunikipati-00/Enterprise-RAG-Engine.git
Set-Location Enterprise-RAG-Engine
.\mvnw.cmd -version
```

### 2. Configure the database and application

For a fresh checkout, create a local environment file. The command preserves any existing file.

```powershell
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
```

Replace the placeholders in `.env` with local values. Keep credentials out of Git. Check the variable names in [.env.example](.env.example), [docker-compose.yml](docker-compose.yml) and [application.properties](src/main/resources/application.properties).

Start Docker and run the following from the repository root.

```powershell
docker compose up -d
docker compose ps
```

Wait for PostgreSQL to become healthy. The local configuration uses database `ragdb` on host port `5433`.

### 3. Prepare Ollama

Start Ollama, then download the chat and embedding models if they are missing.

```powershell
ollama pull llama3.2:1b
ollama pull nomic-embed-text
ollama list
```

The configured Ollama endpoint is `http://localhost:11434`. The vector store uses 768-dimensional embeddings.

### 4. Start the backend

Open the project root in IntelliJ IDEA. In **Run → Edit Configurations → RagApplication**, set the environment variables referenced in `application.properties`, including `JWT_SECRET`. Use database credentials that match the running PostgreSQL instance. Run `RagApplication`.

If those variables are already exported in your PowerShell session, you can instead start the backend from the repository root.

```powershell
.\mvnw.cmd spring-boot:run
```

The backend listens on `http://localhost:8080`. Make sure the Java process receives its environment variables even when Docker Compose has loaded `.env`.

### 5. Start the frontend

Open a second terminal in the project root.

```powershell
Set-Location frontend
npm ci
npm run dev
```

Open the address printed by Vite, normally [localhost:5173](http://localhost:5173). Register an account and try the workshop example above.

## Vercel deployment

The `vercel-demo` branch builds the React UI and Spring API together with
[`Dockerfile.vercel`](Dockerfile.vercel). Caddy serves the UI immediately and waits up
to 45 seconds for the API to accept connections during a cold start. A signed-out
browser should receive HTTP 401 from `/api/auth/me` and HTTP 200 from `/api/auth/csrf`.

The `cloud` profile uses PostgreSQL with pgvector and Gemini's OpenAI-compatible API.
Configure `SPRING_PROFILES_ACTIVE=cloud`, `CLOUD_DB_URL` (JDBC), `CLOUD_DB_USERNAME`,
`CLOUD_DB_PASSWORD`, `JWT_SECRET` and `GEMINI_API_KEY` in Vercel. Keep `COOKIE_SECURE=true`
on HTTPS. In cloud mode the embedding service receives document chunks and queries,
and the chat service can receive retrieved passages. Use sample data for testing.

## Verification

Run the backend checks from the repository root with the required environment variables set. Run the frontend checks in the frontend directory.

```powershell
.\mvnw.cmd clean verify
Set-Location frontend
npm run lint
npm run build
```

### Cloud integration tests

GitHub Actions starts a temporary PostgreSQL 16 service with pgvector. The tests run
the packaged JAR, use real authentication cookies and query the vector store. A local
HTTP fixture supplies deterministic embeddings and chat replies. The suite checks the
provider protocol and answer handling. Live model availability and quality need a separate check.

To repeat these tests locally with Node.js 24 and Java 21 on your PATH, run Maven
`clean verify` first. From the repository root, use a **disposable** pgvector database
named `ragtest` on loopback with user `raguser` and extension creation privileges.
Set `RAG_TEST_DB_PORT` and `RAG_TEST_DB_PASSWORD` for that database and run
`node --test tests/cloud.test.mjs`. The test API uses port 16632 and creates temporary
accounts that remain until the database is discarded.

## Known limitations

- Scanned PDFs need a readable text layer. OCR is outside the current upload pipeline.
- Short, self-contained facts work best. Longer paragraphs, paraphrased questions and facts split across chunks can lead to incomplete or missing answers.
- Similarity measures how closely text matches a query. A high score does not guarantee that the passage answers the question. Check the cited text before relying on a result.
- Local response time depends on the model, hardware and number of question parts.

## Project layout

| Path | Purpose |
| --- | --- |
| [frontend/src](frontend/src) | React pages, components, styles and API clients |
| [controller](src/main/java/com/dhanush/controller) | REST endpoints |
| [service](src/main/java/com/dhanush/service) | Document processing, retrieval and question answering |
| [repository](src/main/java/com/dhanush/repository) | Database access |
| [config](src/main/java/com/dhanush/config) | Security and application configuration |
| [docker-compose.yml](docker-compose.yml) | Local PostgreSQL and pgvector service |
