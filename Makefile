.PHONY: test build verify run serve bench-full docker-run clean

# npm ci always consumes the checked-in lockfile.
test:
	cd web && npm ci && npm test
	./mvnw -B -ntp test

build:
	cd web && npm ci && npm run build
	mkdir -p src/main/resources/static
	cp -R web/dist/. src/main/resources/static/
	./mvnw -B -ntp package

verify:
	./scripts/verify.sh

run:
	./scripts/run.sh

serve: build
	java -jar target/callguard-engine-1.0.0.jar

bench-full:
	./scripts/bench.sh --full

docker-run:
	docker build -t callguard:local .
	docker run --rm callguard:local

clean:
	rm -rf web/dist web/node_modules web/*.tsbuildinfo target callguard.db .jqwik-database
