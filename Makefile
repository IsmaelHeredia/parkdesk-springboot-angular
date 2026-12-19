.PHONY: up-db up down logs psql reset-db test-backend test-frontend e2e e2e-report test-all demo-load demo-clear demo-status

up-db:
	docker compose up -d db

up:
	docker compose --profile app up -d

down:
	docker compose --profile app down

logs:
	docker compose --profile app logs -f

psql:
	docker compose exec db psql -U $${POSTGRES_USER:-parking_user} -d $${POSTGRES_DB:-parking}

reset-db:
	docker compose --profile app down -v

test-backend:
	docker compose --profile app stop backend
	cd backend && mvn clean verify

test-frontend:
	docker compose exec frontend npm test

e2e:
	./e2e/run.sh

e2e-report:
	docker compose -f e2e/docker-compose.yml --profile report up report

test-all: test-backend test-frontend e2e

demo-load:
	./tools/demo.sh load

demo-clear:
	./tools/demo.sh clear

demo-status:
	./tools/demo.sh status
