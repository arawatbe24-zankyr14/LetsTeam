-- =====================================================================
-- LetsTeam - Phase 3 migration (team formation)
--
-- Only needed when you already loaded an older db/schema.sql and want to
-- keep your data. A fresh install just runs db/schema.sql + db/seed.sql.
--
-- Usage:
--   mysql -u root -p < db/phase3-migration.sql
-- =====================================================================

USE letsteam;

-- 1. A project can be open or closed for new teams.
ALTER TABLE projects
    ADD COLUMN status ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN' AFTER max_team_size;

-- 2. The join request row now also records the student's confirmation.
ALTER TABLE join_requests
    MODIFY COLUMN status ENUM('PENDING','APPROVED','REJECTED','ACCEPTED','DECLINED')
        NOT NULL DEFAULT 'PENDING';

-- 3. "My requests" is read by student, so it needs an index.
ALTER TABLE join_requests
    ADD KEY idx_requests_student (student_id);

-- 4. Phase 3 uses the single join_requests workflow instead of a separate
--    invitation table, so the unused table can go.
DROP TABLE IF EXISTS invitations;
