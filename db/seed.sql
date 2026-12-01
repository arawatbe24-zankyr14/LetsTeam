-- =====================================================================
-- LetsTeam - seed data (run AFTER db/schema.sql)
--
--   mysql -u root -p < db/schema.sql
--   mysql -u root -p < db/seed.sql
--
-- IMPORTANT (project decision): teachers cannot register themselves.
-- The only teacher account is the demo account created here:
--
--   email    : teacher@letsteam.edu
--   password : Teacher123!
--
-- The password is stored as a PBKDF2-SHA256 hash (120000 iterations),
-- never as plain text. Students register through the web application.
-- =====================================================================

USE letsteam;

INSERT INTO users (full_name, email, password_hash, role) VALUES
    ('Dr. Elif Kaya',
     'teacher@letsteam.edu',
     'pbkdf2_sha256$120000$sabkEkmKE5EB+bCULitFAw==$Jj5dzXvFfBdw+/gA2KK65Eb2cYj+loOdGelgKEOtMmU=',
     'TEACHER');

-- Two sample projects owned by the demo teacher, so the project list and
-- the team pages have data to show during development.
INSERT INTO projects (teacher_id, title, description, deadline, min_team_size, max_team_size)
SELECT u.id,
       'Campus Navigation Web Application',
       'Build a web application that helps new students navigate the campus: search a room, '
       'show the shortest walking route and display opening hours of buildings.',
       DATE_ADD(CURDATE(), INTERVAL 60 DAY),
       3, 5
FROM users u
WHERE u.email = 'teacher@letsteam.edu';

INSERT INTO projects (teacher_id, title, description, deadline, min_team_size, max_team_size)
SELECT u.id,
       'Library Seat Reservation System',
       'Design and implement a seat reservation system for the university library, including '
       'time slots, cancellation and a simple usage report for the librarian.',
       DATE_ADD(CURDATE(), INTERVAL 45 DAY),
       2, 4
FROM users u
WHERE u.email = 'teacher@letsteam.edu';
