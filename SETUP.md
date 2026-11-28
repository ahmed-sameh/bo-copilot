# Team setup: bo-copilot

Follow these steps in order to run every service on your machine.

## 0. Install once
- **Docker Desktop**, and make sure it's running
- **JDK 21** and **Maven 3.9+** (only needed to run services from IntelliJ)
- **Git** and **Postman**

## 1. Get the code
```bash
git clone <your-repo-url> bo-copilot
cd bo-copilot
cp .env.example .env        # optional: choose OLLAMA_CHAT_MODEL (default qwen3.5:4b)
```

## 2. Start everything
```bash
docker compose up --build -d
```
The first build takes 3 to 5 minutes, because Maven downloads its dependencies.

## 3. Wait until all apps are healthy
```bash
docker compose ps
```
Repeat until all 7 rows say `(healthy)`: postgres, discovery-server, api-gateway, auth-service, request-service, audit-service and copilot-service.

## 4. Check it works
```bash
curl localhost:8080/api/copilot/ping/downstream
```
You should see `"status":"UP"` for both request-service and audit-service.

- Eureka dashboard: http://localhost:8761. All 5 services should be listed.
- Postman: import `postman/bo-copilot.postman_collection.json`, then click **Run collection**. All tests should be green.

## 5. Daily commands
```bash
docker compose logs -f request-service        # follow one service's logs
docker compose up --build -d request-service  # rebuild one service after code changes
docker compose stop                           # stop everything (keeps data)
docker compose up -d                          # start again
docker compose down -v                        # full reset (deletes DB data)
```

## 6. Develop your own service in IntelliJ (faster than rebuilding Docker)
```bash
mvn clean install -DskipTests                 # once: builds common-lib
docker compose stop request-service           # stop the Docker copy of YOUR service
```
Then run `RequestServiceApplication` (or your own service's main class) from IntelliJ.
It joins the others through Eureka automatically, because the defaults point to `localhost`.
Postgres is on `localhost:5433`.

When you finish, run `docker compose up --build -d request-service` to put the Docker copy back.

## 7. If something fails
| Problem | Fix |
| --- | --- |
| A service shows `Exited` | Run `docker compose logs <service> --tail=50` and read the first `Caused by:` line |
| `port is already allocated` | Another app uses 8080 to 8085, 8761 or 5433. Stop it, or change the left-hand port in `docker-compose.yml` |
| Database or Flyway errors after pulling new code | `docker compose down -v`, then `docker compose up --build -d` |
| `UnknownHostException: postgres` | Postgres didn't start. Run `docker compose up postgres` and read its error |
| Still stuck | Send the `Caused by:` line to the team chat |

## Ports
| Service | Port |
| --- | --- |
| api-gateway (**use this one**) | 8080 |
| auth-service | 8081 |
| copilot-service | 8083 |
| request-service | 8084 |
| audit-service | 8085 |
| discovery-server (Eureka) | 8761 |
| Postgres | 5433 (user `postgres`, password `postgres`) |

**Golden rule:** clients and the frontend only call the gateway on port **8080**. The other ports are only for debugging.

## Team rules
- Never commit `.env` (it's in `.gitignore`).
- Never edit a Flyway migration that already ran. Add `V2__...sql`, `V3__...sql` instead.
- Shared code goes only in `common-lib`, and the lead reviews changes to it.
- Work on `feature/<service>-<task>` branches and merge through pull requests.
