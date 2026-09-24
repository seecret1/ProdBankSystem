CREATE SCHEMA IF NOT EXISTS credit_bank;
CREATE SCHEMA IF NOT EXISTS credit_bank_history;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
SET search_path TO credit_bank,credit_bank_history,public;