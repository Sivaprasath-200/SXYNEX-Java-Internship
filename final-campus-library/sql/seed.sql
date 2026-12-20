-- =============================================================================
-- SWYNEX-Final-Java-Project: Sample Seed Data
-- =============================================================================

INSERT INTO members (full_name, email, phone, member_type, active) VALUES
    ('Aarav Sharma',    'aarav.sharma@campus.edu',   '9876543210', 'STUDENT', TRUE),
    ('Priya Nair',      'priya.nair@campus.edu',     '9876501234', 'STUDENT', TRUE),
    ('Dr. Vikram Rao',  'vikram.rao@campus.edu',     '9845012345', 'FACULTY', TRUE),
    ('Prof. Meera Iyer','meera.iyer@campus.edu',     '9811122233', 'FACULTY', TRUE),
    ('Rohan Verma',     'rohan.verma@campus.edu',    '9900112233', 'STUDENT', FALSE);

INSERT INTO books (isbn, title, author, category, item_type, total_copies, available_copies, shelf_location) VALUES
    ('9780134685991', 'Effective Java',                    'Joshua Bloch',          'Computer Science', 'PHYSICAL',  5, 4, 'CS-A1-01'),
    ('9780132350884', 'Clean Code',                        'Robert C. Martin',      'Software Engg',    'PHYSICAL',  4, 3, 'CS-A1-02'),
    ('9780262046305', 'Introduction to Algorithms',        'Thomas H. Cormen',      'Algorithms',       'PHYSICAL',  3, 3, 'CS-B2-05'),
    ('9781491950357', 'Designing Data-Intensive Apps',     'Martin Kleppmann',      'Databases',        'PHYSICAL',  2, 2, 'DB-C1-04'),
    ('9780596007126', 'Head First Design Patterns',        'Eric Freeman',          'Software Engg',    'PHYSICAL',  3, 3, 'CS-A2-07'),
    ('9780199573790', 'Oxford English Dictionary (Ref)',   'Oxford University Press','Reference',       'REFERENCE', 2, 2, 'REF-R1-01'),
    ('9780131103627', 'The C Programming Language (Arch)', 'Kernighan & Ritchie',   'Computer Science', 'REFERENCE', 1, 1, 'REF-R2-03');

-- Sample active and overdue loans matching initial available_copies
INSERT INTO borrow_records (member_id, book_id, issue_date, due_date, return_date, fine_amount, status) VALUES
    (1, 1, CURRENT_DATE - INTERVAL '5 days',  CURRENT_DATE + INTERVAL '9 days',  NULL, 0.00, 'ACTIVE'),
    (2, 2, CURRENT_DATE - INTERVAL '20 days', CURRENT_DATE - INTERVAL '6 days',  NULL, 0.00, 'OVERDUE');
