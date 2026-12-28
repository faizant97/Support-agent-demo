# Support Agent Demo

A small email support automation demo built with Java, Spring Boot, Spring AI, and the Model Context Protocol (MCP). A support agent monitors a local Mailpit inbox, uses an OpenAI chat model to understand incoming requests, looks up customer and order data through an MCP server, and can take actions such as issuing a refund or logging a support ticket. It drafts and sends a reply back to the sender through Mailpit.

The project is intended for local development and demonstration. The MySQL database is initialized with fictional support scenarios, including a repeated product issue and a duplicate charge. The seeded customer records use reserved `.test` email addresses and placeholder contact details.

## How it works

```text
Test email
    │
    ▼
Mailpit inbox ◄── SMTP reply ── Support Agent (Spring Boot, port 8080)
    │                              │
    │ REST API                     │ Spring AI MCP client
    ▼                              ▼
Inbox monitor                 MCP Server (port 8090)
                                   │
                                   ▼
                              MySQL (port 3307)
```

1. The support agent polls Mailpit for unread email every 10 seconds.
2. Spring AI sends the message to the configured OpenAI model with the support system prompt and the MCP tools available to it.
3. The model can query customer, order, payment, product, warranty, and ticket-history data through the MCP server.
4. When appropriate, it can call tools to issue a refund or record a ticket. It then drafts a reply, which the agent sends through Mailpit.

Email content processed by the agent is sent to the configured OpenAI model. Use non-sensitive demo messages with this project.

## Requirements

- Java 25
- Docker Desktop or another Docker Engine with Docker Compose v2.20 or newer. The root Compose file uses Compose `include`.
- An OpenAI API key for running the support agent
- IntelliJ IDEA with the Docker and Spring support plugins for the IDE workflow

## Run from IntelliJ IDEA

Open the repository root directory in IntelliJ IDEA and make sure both Maven projects, `mcp-server/pom.xml` and `support-agent/pom.xml`, are imported. Set the project SDK and both module SDKs to Java 25.

### Start Mailpit and MySQL

Select **Support Services** in the Run Configuration menu and click **Run**. This saved configuration starts the Mailpit and MySQL containers defined by the root [compose.yaml](compose.yaml).

The application modules also include Spring Boot Docker Compose support, which can start their own module-level Compose files when their Spring Boot applications launch. Since **Support Services** has already started both services, disable that automatic startup in the two application run configurations by adding this environment variable:

```text
SPRING_DOCKER_COMPOSE_ENABLED=false
```

### Run the MCP server

Run `mcp-server/src/main/java/org/faizan/test/mcpserver/McpServerApplication.java` from its gutter Run icon. The server listens on port `8090` and exposes its streamable HTTP MCP endpoint at `/mcp`.

### Run the support agent

Add your OpenAI key to the `SupportAgentApplication` run configuration's environment variables:

```text
OPENAI_API_KEY=your-openai-api-key
SPRING_DOCKER_COMPOSE_ENABLED=false
```

Run `support-agent/src/main/java/com/faizan/supportagent/SupportAgentApplication.java`. It listens on port `8080` and begins polling the Mailpit inbox.

## Run from a terminal

Start both infrastructure services from the repository root:

```sh
docker compose up -d
```

In separate terminal windows, start each Spring Boot application. Set `OPENAI_API_KEY` in your shell environment before launching the support agent.

```sh
cd mcp-server
SPRING_DOCKER_COMPOSE_ENABLED=false ./mvnw spring-boot:run
```

```sh
cd support-agent
SPRING_DOCKER_COMPOSE_ENABLED=false ./mvnw spring-boot:run
```

Run the MCP server first, then the support agent. The agent needs both the MCP server and Mailpit to be reachable.

To build either module, run `./mvnw package` from that module directory. To run its tests, run `./mvnw test` there.

## Send a demo email

Once both applications are running, send a test message to the agent through the support agent's helper endpoint. This example matches the seeded duplicate-payment scenario for order `4471`:

```sh
curl -X POST http://localhost:8080/seed-mail \
  --data-urlencode 'from=customer3@example.test' \
  --data-urlencode 'subject=Duplicate charge for order 4471' \
  --data-urlencode 'body=I was charged twice for order 4471. Please check the duplicate payment.'
```

The helper endpoint returns JSON confirming that the message reached Mailpit. The inbox monitor polls every 10 seconds, so processing may take a short time. The agent's decision and action summary appear in the support-agent application log. Open [http://localhost:8025](http://localhost:8025) to view the incoming email and the reply sent by the agent.

Other seeded examples include:

- Send from `customer1@example.test` about a cracked blender jug on order `4198`. The seeded order and ticket history show prior incidents.
- Ask whether product `X200` works on European voltage. This exercises product lookup.
- Send from `customer4@example.test` about order `4502` with a multi-part request. The seeded customer record uses English and Hindi as preferred languages.

## Services and local addresses

| Service | Address | Purpose |
| --- | --- | --- |
| Support agent | `http://localhost:8080` | Receives test email requests at `POST /seed-mail` |
| MCP server | `http://localhost:8090/mcp` | MCP tools used by the support agent |
| Mailpit web UI and REST API | `http://localhost:8025` | Inspect the inbox and sent replies |
| Mailpit SMTP | `localhost:1025` | Accept test mail and agent replies |
| MySQL | `127.0.0.1:3307` | Demo customer, order, payment, and ticket data |

## MCP tools

The MCP server provides read tools for customer lookup, order and product search, duplicate-charge detection, warranty checks, and support-ticket history. It also provides two state-changing tools:

- `issue_refund` records a refund and updates the corresponding payment.
- `log_support_ticket` stores the support interaction and resolution.

The sample MySQL credentials are defined in `mcp-server/compose.yaml` and `mcp-server/src/main/resources/application.properties`. They are for this local demo only.

## Configuration

The main settings are in each module's `src/main/resources/application.properties` file.

- `OPENAI_API_KEY` supplies the OpenAI API key. The key is read from the environment and is not stored in the repository.
- `spring.ai.openai.chat.model` selects the chat model. The current default is `gpt-5.4-mini-2026-03-17`.
- `support-agent.inbox.poll-interval` sets the inbox polling interval in milliseconds.
- `support-agent.inbox.address` sets the support mailbox address.
- `spring.datasource.*` configures the MCP server's MySQL connection.

Override these values with environment variables or through the IntelliJ run configuration environment fields.

## Data and reset

MySQL runs without a named data volume. Its state remains in the current container and is removed when that container is removed. The initialization scripts in `mcp-server/db/init` populate the database when MySQL initializes a fresh data directory.

Mailpit stores its local database under `support-agent/data`, which is ignored by Git. Stopping containers preserves their data. To stop the services and remove their containers, run this from the repository root:

```sh
docker compose down
```

Removing the MySQL container resets its database on the next start. Removing `support-agent/data` resets Mailpit's saved inbox.

## Project layout

```text
.
├── compose.yaml                  # Includes the Mailpit and MySQL service definitions
├── .run/                         # Shared IntelliJ Support Services run configuration
├── mcp-server/
│   ├── db/init/                  # MySQL schema and fictional seed scenarios
│   └── src/main/java/            # MCP server, domain model, repositories, and tools
└── support-agent/
    └── src/main/java/            # Inbox polling, agent orchestration, and email handling
```
