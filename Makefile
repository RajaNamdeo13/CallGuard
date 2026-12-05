SHELL := /bin/bash
.PHONY: build test run demo docker-run clean
build:
	cd frontend && npm ci && npm run build
	cd backend && mvn -q -DskipTests package

test:
	cd frontend && npm ci && npm test
	cd backend && mvn -q test

demo:
	@echo "Seeded demo data is included in the CallGuard console."
run: docker-run
docker-run:
	docker build --pull -t callguard:1.0.0 . && docker run --rm -p 8080:8080 callguard:1.0.0
clean:
	rm -rf frontend/dist frontend/node_modules backend/target callguard.db
