.PHONY: help bootstrap up down restart build package deploy-local destroy-local seed test test-unit test-integration test-e2e lint format logs localstack-status localstack-resources queues dlqs replay-dlq ses-messages clean

help:
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-20s\033[0m %s\n", $$1, $$2}'

bootstrap: ## Check prerequisites and prepare environment
	@echo "Checking prerequisites..."
	@command -v docker >/dev/null 2>&1 || { echo "Docker is required"; exit 1; }
	@command -v docker compose >/dev/null 2>&1 || { echo "Docker Compose is required"; exit 1; }
	@cp -n .env.example .env 2>/dev/null || true
	@echo "Environment ready"

up: ## Start all services
	docker compose up -d
	@echo "Waiting for LocalStack to be ready..."
	@sleep 10
	$(MAKE) localstack-status

down: ## Stop all services
	docker compose down

restart: down up ## Restart all services

build: ## Build the backend
	cd backend && mvn clean package -DskipTests

package: build ## Package the backend

deploy-local: ## Deploy infrastructure to LocalStack
	@echo "Deploying local infrastructure..."
	cd infrastructure/terraform/environments/local && terraform init && terraform apply -auto-approve
	@echo "Running seed data..."
	$(MAKE) seed

destroy-local: ## Destroy local infrastructure
	cd infrastructure/terraform/environments/local && terraform destroy -auto-approve

seed: ## Seed demo data
	@echo "Seeding demo data..."
	@chmod +x infrastructure/localstack/scripts/seed.sh
	@./infrastructure/localstack/scripts/seed.sh

test: test-unit test-integration test-e2e ## Run all tests

test-unit: ## Run unit tests
	cd backend && mvn test -Dtest=*Test

test-integration: ## Run integration tests
	cd backend && mvn verify -Dskip.unit.tests=true -Dit.test=*IntegrationTest

test-e2e: ## Run E2E tests
	cd tests/e2e && npm test

lint: ## Run linters
	cd backend && mvn verify -DskipTests -P lint

format: ## Format code
	cd backend && mvn spotless:apply

logs: ## Show logs
	docker compose logs -f

localstack-status: ## Check LocalStack status
	@echo "LocalStack Status:"
	@curl -s http://localhost:4566/_localstack/health | python3 -m json.tool 2>/dev/null || curl -s http://localhost:4566/_localstack/health

localstack-resources: ## List LocalStack resources
	@echo "=== S3 Buckets ==="
	@aws --endpoint-url=http://localhost:4566 s3 ls 2>/dev/null || echo "No buckets"
	@echo "=== DynamoDB Tables ==="
	@aws --endpoint-url=http://localhost:4566 dynamodb list-tables --output table 2>/dev/null || echo "No tables"
	@echo "=== SQS Queues ==="
	@aws --endpoint-url=http://localhost:4566 sqs list-queues 2>/dev/null || echo "No queues"

queues: ## List SQS queues with message count
	@echo "=== SQS Queues ==="
	@aws --endpoint-url=http://localhost:4566 sqs list-queues | python3 -c "import json,sys; qs=json.load(sys.stdin).get('QueueUrls',[]); [print(q) for q in qs]" 2>/dev/null

dlqs: ## Show DLQ message counts
	@echo "=== DLQ Message Counts ==="
	@for url in $$(aws --endpoint-url=http://localhost:4566 sqs list-queues | python3 -c "import json,sys; qs=json.load(sys.stdin).get('QueueUrls',[]); [print(q) for q in qs if 'dlq' in q.lower()]" 2>/dev/null); do \
		count=$$(aws --endpoint-url=http://localhost:4566 sqs get-queue-attributes --queue-url $$url --attribute-names ApproximateNumberOfMessages --output text 2>/dev/null); \
		echo "$$url -> $$count"; \
	done

replay-dlq: ## Replay messages from DLQ to main queue
	@echo "Replaying DLQ messages..."

ses-messages: ## Show SES sent messages
	@echo "=== SES Messages ==="
	@aws --endpoint-url=http://localhost:4566 ses list-identities 2>/dev/null
	@aws --endpoint-url=http://localhost:4566 ses get-send-statistics 2>/dev/null

clean: ## Clean build artifacts
	cd backend && mvn clean
	rm -rf node_modules
