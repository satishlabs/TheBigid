.PHONY: test package run stop docs images ci compose-up compose-down k8s-up k8s-dashboard jenkins-up jenkins-down jenkins-sync db

test:
	./scripts/ci/test.sh

package:
	./scripts/package.sh

images:
	./scripts/ci/build-images.sh

ci: test images

run compose-up:
	./scripts/ci/deploy-compose.sh

stop compose-down:
	docker compose -f deploy/docker/docker-compose.yml down

k8s-up:
	./scripts/ci/build-images.sh
	./scripts/ci/deploy-k8s.sh

k8s-dashboard:
	./scripts/ci/k8s-dashboard.sh

jenkins-up:
	@echo "Jenkins is already running at http://localhost:8080"
	@echo "Open the bigid job: http://localhost:8080/job/bigid"

jenkins-sync:
	./scripts/ci/configure-jenkins.sh
	@echo "Restart Jenkins after this so it loads the GitHub SCM job."

jenkins-down:
	@echo "Host Jenkins stays on http://localhost:8080; stop it from Homebrew if needed."

db:
	./scripts/db.sh

docs:
	@echo "Compose UI: http://localhost:8088"
	@echo "Swagger UI: http://localhost:8088/swagger-ui.html"
	@echo "OpenAPI:    http://localhost:8088/api/v1/openapi"
	@echo "Postgres:   localhost:5435  db=bigid user=bigid"
	@echo "Adminer:    http://localhost:8085"
	@echo "DB browser: http://localhost:8088/admin/database  (admin / password1)"
	@echo "K8s pods:   make k8s-dashboard  then http://127.0.0.1:8443"
	@echo "Jenkins CI: http://localhost:8080/job/bigid"
	@echo "GitHub:     https://github.com/satishlabs/TheBigid"
	@echo "Docker Hub: https://hub.docker.com/repository/docker/prasadsatish06/thebigid"
