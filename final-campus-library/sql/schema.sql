-- =============================================================================
-- SWYNEX-Final-Java-Project: Smart Campus & Library Resource Management System
-- PostgreSQL Relational Schema (Normalized 3NF)
-- =============================================================================

DROP TABLE IF EXISTS borrow_records CASCADE;
DROP TABLE IF EXISTS books CASCADE;
DROP TABLE IF EXISTS members CASCADE;

-- -----------------------------------------------------------------------------
-- 1. Members Table (Students & Faculty)
-- -----------------------------------------------------------------------------
CREATE TABLE members (
    member_id   BIGSERIAL PRIMARY KEY,
    full_name   VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL UNIQUE,
    phone       VARCHAR(15)  NOT NULL,
    member_type VARCHAR(20)  NOT NULL CHECK (member_type IN ('STUDENT', 'FACULTY')),
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- -----------------------------------------------------------------------------
-- 2. Books Catalog Table (Physical & Reference Items)
-- -----------------------------------------------------------------------------
CREATE TABLE books (
    book_id          BIGSERIAL PRIMARY KEY,
    isbn             VARCHAR(20)  NOT NULL UNIQUE,
    title            VARCHAR(200) NOT NULL,
    author           VARCHAR(150) NOT NULL,
    category         VARCHAR(80)  NOT NULL,
    item_type        VARCHAR(20)  NOT NULL CHECK (item_type IN ('PHYSICAL', 'REFERENCE')),
    total_copies     INTEGER      NOT NULL CHECK (total_copies > 0),
    available_copies INTEGER      NOT NULL CHECK (available_copies >= 0 AND available_copies <= total_copies),
    shelf_location   VARCHAR(60)  NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- -----------------------------------------------------------------------------
-- 3. Borrow Records Table (Circulation & Fine Tracking)
-- -----------------------------------------------------------------------------
CREATE TABLE borrow_records (
    record_id   BIGSERIAL PRIMARY KEY,
    member_id   BIGINT         NOT NULL REFERENCES members (member_id) ON DELETE RESTRICT,
    book_id     BIGINT         NOT NULL REFERENCES books (book_id) ON DELETE RESTRICT,
    issue_date  DATE           NOT NULL,
    due_date    DATE           NOT NULL CHECK (due_date >= issue_date),
    return_date DATE,
    fine_amount NUMERIC(10, 2) NOT NULL DEFAULT 0.00 CHECK (fine_amount >= 0),
    status      VARCHAR(20)    NOT NULL CHECK (status IN ('ACTIVE', 'RETURNED', 'OVERDUE')),
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Performance indexes for frequent search & reporting queries
CREATE INDEX idx_members_type_active ON members (member_type, active);
CREATE INDEX idx_books_title ON books (LOWER(title));
CREATE INDEX idx_books_author ON books (LOWER(author));
CREATE INDEX idx_borrow_records_member ON borrow_records (member_id, status);
CREATE INDEX idx_borrow_records_book ON borrow_records (book_id, status);
CREATE INDEX idx_borrow_records_due_date ON borrow_records (status, due_date);
