# Spring Boot DynamoDB Demo

A RESTful API built with Spring Boot and AWS DynamoDB, demonstrating local development setup, uniqueness enforcement via lookup tables, GSI-based queries, optimistic locking, and batch operations.

---

## Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 17 | Language |
| Spring Boot | 4.0.6 | Application framework |
| AWS SDK v2 | 2.26.7 | DynamoDB client |
| DynamoDB Enhanced Client | 2.26.7 | Object mapping |
| DynamoDB Local | 3.3.0 | Local DynamoDB instance |
| Docker | - | Container for DynamoDB Local |
| Lombok | - | Boilerplate reduction |
| Maven | 3.x | Build tool |

---

## Local Setup

### Prerequisites
- Java 17
- Maven 3.x
- Docker Desktop
- AWS CLI

### 1. Start DynamoDB Local

```bash
cd docker
docker compose up -d
```

Verify it is running:

```bash
curl http://localhost:8000
# Expected: {"__type":"...MissingAuthenticationToken",...}
```

### 2. Create DynamoDB Tables

DynamoDB Local runs in-memory and resets on every container restart. Run the script to recreate all tables in one command:

```bash
./docker/create-tables.sh
```

Or run the commands individually:

```bash
# Main user table with country GSI
AWS_ACCESS_KEY_ID=dummy AWS_SECRET_ACCESS_KEY=dummy aws dynamodb create-table \
  --table-name user \
  --attribute-definitions AttributeName=id,AttributeType=S AttributeName=country,AttributeType=S \
  --key-schema AttributeName=id,KeyType=HASH \
  --global-secondary-indexes '[{"IndexName":"country-index","KeySchema":[{"AttributeName":"country","KeyType":"HASH"}],"Projection":{"ProjectionType":"ALL"}}]' \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url http://localhost:8000 --region us-east-1

# Email uniqueness lookup table
AWS_ACCESS_KEY_ID=dummy AWS_SECRET_ACCESS_KEY=dummy aws dynamodb create-table \
  --table-name user-email \
  --attribute-definitions AttributeName=email,AttributeType=S \
  --key-schema AttributeName=email,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url http://localhost:8000 --region us-east-1

# Username uniqueness lookup table
AWS_ACCESS_KEY_ID=dummy AWS_SECRET_ACCESS_KEY=dummy aws dynamodb create-table \
  --table-name user-username \
  --attribute-definitions AttributeName=userName,AttributeType=S \
  --key-schema AttributeName=userName,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url http://localhost:8000 --region us-east-1

# Mobile uniqueness lookup table
AWS_ACCESS_KEY_ID=dummy AWS_SECRET_ACCESS_KEY=dummy aws dynamodb create-table \
  --table-name user-mobile \
  --attribute-definitions AttributeName=mobile,AttributeType=S \
  --key-schema AttributeName=mobile,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url http://localhost:8000 --region us-east-1
```

### 3. DynamoDB Admin UI (Optional)

A web UI to browse and manage your local DynamoDB tables.

```bash
npm install -g dynamodb-admin
dynamodb-admin
```

Open http://localhost:8001 in your browser.

> Requires Node.js. DynamoDB Local must be running on port 8000.

### 4. Configure Application

`src/main/resources/application.yml` is pre-configured for local development:

```yaml
aws:
  region: us-east-1
  accessKey: dummy
  secretKey: dummy
  dynamodb:
    endpoint: http://localhost:8000
```

Remove `aws.dynamodb.endpoint` when deploying to real AWS and replace credentials with actual values.

### 5. Run the Application

```bash
./mvnw spring-boot:run
```

The app verifies all four tables exist on startup and logs:
```
DynamoDB table 'user' is ready
DynamoDB table 'user-email' is ready
DynamoDB table 'user-username' is ready
DynamoDB table 'user-mobile' is ready
```

---

## DynamoDB Table Design

### `user` (main table)

| Attribute | Type | Role |
|---|---|---|
| `id` | String | Partition key |
| `userName` | String | - |
| `email` | String | - |
| `mobile` | String | - |
| `country` | String | GSI partition key (`country-index`) |
| `createdAt` | String | - |
| `version` | Number | Optimistic locking |

### Uniqueness Lookup Tables

| Table | Partition Key | Stores |
|---|---|---|
| `user-email` | `email` | `userId` |
| `user-username` | `userName` | `userId` |
| `user-mobile` | `mobile` | `userId` |

Each create/update uses a **DynamoDB transaction** across all four tables with `attribute_not_exists` conditions to enforce uniqueness atomically.

---

## API Endpoints

Base URL: `http://localhost:8080`

### Create User
```
POST /api/users
```
```json
{
  "userName": "adil-ahmed",
  "email": "adil@example.com",
  "mobile": "+1234567890",
  "country": "Pakistan"
}
```
Returns `201 Created` or `409 Conflict` if userName, email, or mobile is already in use.

---

### Get All Users
```
GET /api/users
```

---

### Get User by ID
```
GET /api/users/{id}
```

---

### Get Users by Country
```
GET /api/users/search/country/{country}
```
Powered by the `country-index` GSI — no table scan.

---

### Update User
```
PUT /api/users/{id}
```
```json
{
  "userName": "adil-ahmed_updated",
  "email": "adil.updated@example.com",
  "mobile": "+9876543210",
  "country": "Pakistan"
}
```
Returns `409 Conflict` if:
- `userName`, `email`, or `mobile` is already taken by another user
- User was modified by a concurrent request (optimistic lock conflict) — retry with a fresh read

---

### Delete by ID
```
DELETE /api/users/{id}
```

### Delete by Email
```
DELETE /api/users/email/{email}
```

### Delete by Username
```
DELETE /api/users/username/{userName}
```

### Delete by Mobile
```
DELETE /api/users/mobile/{mobile}
```

### Delete All Users by Country
```
DELETE /api/users/country/{country}
```
Deletes all users in the given country in batches of 25 (100 DynamoDB operations per transaction).

---

## Postman Collection

Import `postman/springboot-dynamodb-demo.postman_collection.json` into Postman.

The **Create User** request automatically saves the returned `id` into the `userId` collection variable, so all subsequent requests (Get, Update, Delete by ID) work without manual copy-paste.

---

## Key Design Decisions

### Uniqueness Without UNIQUE Constraint
DynamoDB has no built-in unique constraint. Uniqueness is enforced via separate lookup tables (`user-email`, `user-username`, `user-mobile`) combined with DynamoDB transactions and `attribute_not_exists` conditions. If any uniqueness condition fails, the entire transaction rolls back atomically.

### Optimistic Locking
The `version` field (annotated with `@DynamoDbVersionAttribute`) prevents lost updates when two requests update the same user concurrently. The second writer receives a `409 Conflict` and must retry with a fresh read.

### GSI for Country Search
`country` is a top-level attribute with a Global Secondary Index (`country-index`), enabling efficient queries by country without a table scan.

### Batch Delete Limit
DynamoDB transactions support a maximum of 100 operations. Since each user delete touches 4 tables, batch deletes are capped at **25 users per transaction**.
