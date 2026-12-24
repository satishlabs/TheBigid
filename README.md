# BIGID

Location-based social app rewritten as a full stack:

- JDK 25 and Spring Boot 4.2 microservices
- API gateway, identity, content, social, and notification services
- Kafka for domain events, nearby alerts, and live updates
- PostgreSQL 18 with Flyway
- React 19 + Vite frontend
- Docker Compose, Jenkins, GitHub Actions, and Kubernetes delivery

## Prerequisites

- JDK 25
- Maven 3.9+
- Node.js 22+
- Docker
- Optional: kubectl and a local cluster

## Local development

Start PostgreSQL, or use Compose for the whole stack.

```bash
# API services, after PostgreSQL and Kafka are up
cd backend
mvn -pl content-service -am spring-boot:run -Dspring-boot.run.profiles=local
# then identity-service, social-service, notification-service, and gateway

# UI
cd frontend
npm install
npm run dev
```

The UI runs at http://localhost:5173 and proxies `/api` to http://localhost:8088. Use the theme menu in the top bar to switch Harbor, Slate, Forest, and Midnight.

Seeded local users:

- `demo` / `password1`
- `admin` / `password1`

Create the local database if you are not using Compose. Host PostgreSQL already uses port 5432, so point local services at the Compose database on 5435, or create `bigid` on the host server.

```sql
CREATE USER bigid WITH PASSWORD 'bigid';
CREATE DATABASE bigid OWNER bigid;
```

## Docker Compose

```bash
docker compose -f deploy/docker/docker-compose.yml up --build
```

- Frontend: http://localhost:8088
- API through the UI: http://localhost:8088/api/v1
- Swagger UI: http://localhost:8088/swagger-ui.html
- OpenAPI JSON: http://localhost:8088/api/v1/openapi
- Jenkins: http://localhost:8080
- PostgreSQL: `localhost:5435`, database `bigid`, user `bigid`, password `bigid`
- Adminer: http://localhost:8085 (opens the BIGID database with the BIGID, Slate, and Midnight themes)
- Database browser: http://localhost:8088/admin/database after logging in as `admin` / `password1`

Host port 5432 is the machine PostgreSQL, which does not contain the BIGID database. Adminer opens the Compose database automatically. `make db` prints tables, row counts, users, and posts.

```bash
make db    # list Compose databases, tables, and sample rows
```

In Swagger UI, call `/api/v1/auth/login`, copy the `token`, click **Authorize**, and paste the JWT.

Copy `.env.example` values into your environment as needed. Change `JWT_SECRET` before any shared deployment.

AI writing help works out of the box with BIGID Assist. Set `BIGID_AI_API_KEY` to use an OpenAI-compatible model for compose polish and thread summaries.

## CI/CD

Jenkins, GitHub Actions, Docker, and Kubernetes all use the same scripts in `scripts/ci/`.

```bash
make test          # backend + frontend
make images        # build all Docker images
make compose-up    # deploy Compose and smoke-test
make k8s-up        # build images, deploy Kubernetes, smoke-test
make jenkins-up    # Jenkins job at http://localhost:8080/job/bigid
```

### GitHub Actions

Repository: https://github.com/satishlabs/TheBigid

- `.github/workflows/ci.yml` runs on every push and pull request: tests, image builds, and a Compose smoke test on `master`/`main`.
- `.github/workflows/cd.yml` publishes images to Docker Hub `prasadsatish06/thebigid` on `master`/`main`. Add repository secrets `DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`. Dev deploys automatically. Staging and production use GitHub environments and wait for approval. If `KUBE_CONFIG_DATA` is set to a base64-encoded kubeconfig, those approved jobs also deploy to Kubernetes.

### Jenkins

Jenkins is the host controller at http://localhost:8080.

The `bigid` job checks out https://github.com/satishlabs/TheBigid.git, then tests, packages, builds `prasadsatish06/thebigid:<service>-<tag>` images, and pushes them to Docker Hub. After a successful build it deploys **dev** (Compose) automatically. **Staging** and **production** wait for a Jenkins approval before Kubernetes is deployed. If the cluster API is down, the job starts Minikube and continues the deploy. It polls GitHub every minute, so a commit that is pushed to `master` starts the pipeline without a manual build. Run `make jenkins-sync` if the job is not yet attached to GitHub.

### Kubernetes

```bash
make k8s-up
```

Or apply the manifests directly:

```bash
kubectl apply -f deploy/k8s/00-namespace.yaml
kubectl apply -k deploy/k8s
# or, without Kustomize:
# kubectl apply -f deploy/k8s/
```

The numbered files keep namespace and secrets ahead of the workloads. Ingress sends `/` to the frontend and `/api` to the gateway. On Minikube you can also open the UI at `http://$(minikube ip):30088`.

To see the pods in Kubernetes Dashboard:

```bash
make k8s-dashboard
```

Then open http://127.0.0.1:8443, paste the printed token, and select the `bigid` namespace.

## Packaging

```bash
make package
```

This writes:

- `backend/gateway/target/gateway.jar` — public API gateway
- `backend/*-service/target/*.jar` — identity, content, social, and notification services
- `dist/bigid-1.0.0/` — runnable bundle with API jar, frontend build, Docker, and Kubernetes files
- `dist/bigid-1.0.0.tar.gz` — archive of that bundle

Run the packaged API with:

```bash
java -jar backend/gateway/target/gateway.jar
```

## Tests

```bash
make test
```
