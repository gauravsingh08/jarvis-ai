# PostgreSQL + pgvector Setup (Windows)

This phase uses a **second database** for vectors:

| Concern | Engine | Database |
|---------|--------|----------|
| Chat history | MySQL | `jarvis` |
| Embeddings / ANN search | PostgreSQL + pgvector | `jarvis_vector` |

## 1. Install PostgreSQL 17

```powershell
winget install --id PostgreSQL.PostgreSQL.17 -e
```

During setup (or via Stack Builder defaults):

- Port: `5432`
- Superuser: `postgres`
- Password: set one and export it for the app:

```powershell
$env:POSTGRES_PASSWORD = "your-password"
```

Default in `application.yml` is `postgres` via `${POSTGRES_PASSWORD:postgres}`.

## 2. Create the vector database

```powershell
& "C:\Program Files\PostgreSQL\17\bin\psql.exe" -U postgres -c "CREATE DATABASE jarvis_vector;"
```

## 3. Install the pgvector extension (Windows)

Official pgvector does **not** ship Windows binaries. Options:

### Option A — Community prebuilt (fastest)

1. Download the zip matching PG 17 from  
   https://github.com/andreiramani/pgvector_pgsql_windows/releases  
   (e.g. `vector.v0.8.2-pg17.zip`)
2. Extract so that:
   - `vector.dll` → `C:\Program Files\PostgreSQL\17\lib\`
   - `vector.control` + `vector--*.sql` → `C:\Program Files\PostgreSQL\17\share\extension\`
3. Restart the PostgreSQL Windows service.
4. Enable:

```powershell
& "C:\Program Files\PostgreSQL\17\bin\psql.exe" -U postgres -d jarvis_vector -c "CREATE EXTENSION IF NOT EXISTS vector;"
```

### Option B — Build from source

Requires Visual Studio C++ (x64 Native Tools):

```bat
set "PGROOT=C:\Program Files\PostgreSQL\17"
cd %TEMP%
git clone --branch v0.8.2 https://github.com/pgvector/pgvector.git
cd pgvector
nmake /F Makefile.win
nmake /F Makefile.win install
```

Then `CREATE EXTENSION vector` as above.

### Option C — Docker (if installed later)

```powershell
docker run -d --name jarvis-pgvector -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=jarvis_vector -p 5432:5432 pgvector/pgvector:pg17
```

## 4. Application auto-check

On startup, JARVIS runs `VectorSchemaInitializer` which:

1. Connects to `jdbc:postgresql://localhost:5432/jarvis_vector`
2. Runs `CREATE EXTENSION IF NOT EXISTS vector`
3. Creates `document_embedding` with a `vector(768)` column
4. Creates an **HNSW** index (`vector_cosine_ops`) by default
5. Fails fast with a clear error if pgvector / Postgres is unavailable

## 5. Verify

```sql
SELECT * FROM pg_extension WHERE extname = 'vector';
SELECT COUNT(*) FROM document_embedding;
```

API smoke test:

```powershell
curl -X POST http://localhost:8080/api/vector/search -H "Content-Type: application/json" -d "{\"text\":\"Spring Boot\",\"topK\":5}"
```
