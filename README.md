### Installation

#### LocalStack token

LocalStack requires a Personal Auth Token for usage.

1. Create `.localstack.env` from `.localstack.env.example` in the root of the project.
2. Sign up at https://app.localstack.cloud, choose AWS and non-commercial usage, and copy your Personal Auth Token from the Getting Started page or Settings > Auth tokens.
3. Insert the token into `.localstack.env` and save the file.

#### Environment configuration

1. Create `.env` from `.env.example` in the root of the project.
2. Replace the example Keycloak bootstrap and test-user passwords with strong local values. The test accounts are provisioned automatically; do not use these credentials for production.
3. Review the remaining configuration values and update them if necessary.
4. Keep your actual credentials and tokens out of version control.

### Local deployment

In local deployment mode, infrastructure components run in Docker containers, while microservices run directly on the local machine.

1. Start the infrastructure components using Docker Compose:

   ```bash
   docker compose up -d resource-db song-db rabbitmq localstack
   ```

2. Configure the following environment variables for both `resource-service` and `resource-processor` in their respective run configurations:

   ```text
   SPRING_RABBITMQ_HOST=localhost
   SPRING_RABBITMQ_PORT=5672
   SPRING_RABBITMQ_USERNAME=app_user
   SPRING_RABBITMQ_PASSWORD=app_password
   ```

3. Start the microservices in the following order:
   - Eureka Server
   - API Gateway
   - Song Service
   - Resource Service
   - Resource Processor

4. Verify that all microservices are registered in Eureka and that their health endpoints return `UP`.

The remaining configuration uses the default values defined in the application configuration files.

### Full Docker deployment

In full Docker deployment mode, all microservices and infrastructure components run as Docker Compose services.

1. Make sure `.env` and `.localstack.env` are configured.
2. Build and start all services:

   ```bash
   docker compose up -d --build
   ```

3. Check container status:

   ```bash
   docker compose ps
   ```

4. Verify that all application health endpoints return `UP`.

Docker Compose automatically loads configuration values from `.env` and `.localstack.env`. No additional IDE configuration or manual application profile switching is required.

Keycloak is available at `http://localhost:8086`. On a fresh database, it imports the `microservices` realm, client, and roles from `keycloak/realm/microservices-realm.json`; the `keycloak-init` job then provisions the ADMIN and USER test accounts from `.env`. Realm import skips a realm that already exists in the persistent Keycloak database, so changes to the JSON are not automatically reconciled on restarts.

### Centralized application logs

The Spring Boot loggers write ECS-formatted logs to stdout/stderr. `resource-service` and `song-service` also emit plain-text Tomcat access logs. Alloy collects logs from the seven application services and sends them to Loki, which persists them in the `loki-data` Docker volume.

By default, the Loki API is available at `http://localhost:3100` (override with `LOKI_PORT`). Query it with LogQL selectors such as:

```text
{service_name="resource-service"}
{service_name=~"api-gateway|resource-service|resource-processor|song-service|storage-service|eureka-server|config-server"}
```

For example, use the Loki HTTP API's `query_range` endpoint with the first selector to retrieve recent resource-service logs. The stable `service_name` label is the Compose service name, independent of container instance suffixes.

### Stopping the environment

To stop all containers:

```bash
docker compose down
```