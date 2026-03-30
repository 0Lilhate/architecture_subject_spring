# SecureMail: Local Infrastructure

## Quick Start

```bash
# 1. Copy environment variables
cp .env.example .env

# 2. Start infrastructure (PostgreSQL + GreenMail)
docker-compose up -d

# 3. Verify everything is running
docker-compose ps

# 4. Check PostgreSQL
docker exec securemail-postgres psql -U securemail -d securemail -c "\dn"
# Expected: auth_schema, document_schema, email_schema, sync_schema

# 5. Check GreenMail
curl http://localhost:8090/api/service/readiness
# Expected: HTTP 200
```

## Components

### PostgreSQL (required)
- **Port:** 5432
- **Database:** securemail
- **User/Password:** securemail / securemail_dev
- **Schemas:** auth_schema, document_schema, email_schema, sync_schema
- Schemas are created automatically by `docker/postgres/init.sql`
- Tables are created by Flyway migrations on service startup

### GreenMail (required)
Test mail server supporting both SMTP and IMAP.
Emails sent via SMTP are immediately available via IMAP — enables full send→receive cycle testing.

- **SMTP:** localhost:3025
- **IMAP:** localhost:3143
- **HTTP API:** localhost:8090
- **Test mailbox:** testuser@securemail.local / testpass

## JDBC URLs for Services

Use these when running services locally (outside Docker):

```
# Auth Service
jdbc:postgresql://localhost:5432/securemail?currentSchema=auth_schema

# Document Service
jdbc:postgresql://localhost:5432/securemail?currentSchema=document_schema

# Email Service
jdbc:postgresql://localhost:5432/securemail?currentSchema=email_schema

# Sync Service
jdbc:postgresql://localhost:5432/securemail?currentSchema=sync_schema
```

## Mail Configuration for Services

When running services locally:

```yaml
# SMTP (for sending)
spring.mail.host: localhost
spring.mail.port: 3025
spring.mail.username: testuser@securemail.local
spring.mail.password: testpass

# IMAP (for receiving)
mail.imap.host: localhost
mail.imap.port: 3143
mail.imap.username: testuser@securemail.local
mail.imap.password: testpass
```

## Useful Commands

```bash
# Stop everything
docker-compose down

# Stop and remove volumes (reset data)
docker-compose down -v

# View logs
docker-compose logs -f postgres
docker-compose logs -f mailserver

# Restart single service
docker-compose restart postgres
```

## Port Map

| Component    | Port  | Purpose         |
|-------------|-------|-----------------|
| PostgreSQL  | 5432  | Database        |
| GreenMail   | 3025  | SMTP            |
| GreenMail   | 3143  | IMAP            |
| GreenMail   | 8090  | HTTP API        |
| Gateway     | 8080  | API entry point |
| Auth        | 8081  | Auth Service    |
| Document    | 8082  | Document Service|
| Email       | 8083  | Email Service   |
| Sync        | 8084  | Sync Service    |
