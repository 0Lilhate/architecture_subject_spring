--liquibase formatted sql

--changeset securemail:000-create-schema
CREATE SCHEMA IF NOT EXISTS auth_schema;
