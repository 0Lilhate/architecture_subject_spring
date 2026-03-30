-- =============================================================
-- SecureMail: PostgreSQL initialization script
-- Creates schemas for each microservice.
-- Each service connects via JDBC with ?currentSchema=<schema>
-- =============================================================

CREATE SCHEMA IF NOT EXISTS auth_schema;
CREATE SCHEMA IF NOT EXISTS document_schema;
CREATE SCHEMA IF NOT EXISTS email_schema;
CREATE SCHEMA IF NOT EXISTS sync_schema;

-- Grant usage to the default user (from POSTGRES_USER env)
-- In production, each service would have its own DB user.
GRANT ALL PRIVILEGES ON SCHEMA auth_schema TO securemail;
GRANT ALL PRIVILEGES ON SCHEMA document_schema TO securemail;
GRANT ALL PRIVILEGES ON SCHEMA email_schema TO securemail;
GRANT ALL PRIVILEGES ON SCHEMA sync_schema TO securemail;
