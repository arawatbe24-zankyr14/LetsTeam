-- =====================================================================
-- LetsTeam - Student Project Team Management System
-- Database schema for MySQL 8.x / MariaDB 10.5+ (utf8mb4)
--
-- Usage:
--   mysql -u root -p < db/schema.sql
--   mysql -u root -p < db/seed.sql
--
-- The script is re-runnable: it drops the tables in dependency order.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS letsteam
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE letsteam;

-- Drop in reverse dependency order -------------------------------------
DROP TABLE IF EXISTS allocation_runs;
DROP TABLE IF EXISTS invitations;
DROP TABLE IF EXISTS join_requests;
DROP TABLE IF EXISTS team_members;
DROP TABLE IF EXISTS teams;
DROP TABLE IF EXISTS projects;
DROP TABLE IF EXISTS users;

-- ---------------------------------------------------------------------
-- users: teachers and students.
-- Teachers are created by the seed script only (no teacher self-registration).
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,          -- PBKDF2, never plain text
    role          ENUM('TEACHER','STUDENT') NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- projects: created by a teacher, with deadline and team size limits.
-- ---------------------------------------------------------------------
CREATE TABLE projects (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    teacher_id    BIGINT       NOT NULL,
    title         VARCHAR(150) NOT NULL,
    description   TEXT         NOT NULL,
    deadline      DATE         NOT NULL,
    min_team_size INT          NOT NULL,
    max_team_size INT          NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_projects_teacher (teacher_id),
    CONSTRAINT fk_projects_teacher FOREIGN KEY (teacher_id) REFERENCES users (id),
    CONSTRAINT chk_projects_min CHECK (min_team_size >= 1),
    CONSTRAINT chk_projects_max CHECK (max_team_size >= min_team_size)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- teams: one team per project, led by a student of that project.
-- ---------------------------------------------------------------------
CREATE TABLE teams (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    project_id BIGINT       NOT NULL,
    name       VARCHAR(100) NOT NULL,
    leader_id  BIGINT       NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_teams_project_name (project_id, name),
    KEY idx_teams_project (project_id),
    KEY idx_teams_leader (leader_id),
    CONSTRAINT fk_teams_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_teams_leader FOREIGN KEY (leader_id) REFERENCES users (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- team_members: a student can be in only ONE team per project.
-- The unique key on (student_id, project_id) enforces that rule in the
-- database itself, not only in Java code.
-- ---------------------------------------------------------------------
CREATE TABLE team_members (
    id         BIGINT    NOT NULL AUTO_INCREMENT,
    team_id    BIGINT    NOT NULL,
    student_id BIGINT    NOT NULL,
    project_id BIGINT    NOT NULL,
    joined_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_members_team_student (team_id, student_id),
    UNIQUE KEY uk_members_student_project (student_id, project_id),
    KEY idx_members_project (project_id),
    CONSTRAINT fk_members_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_members_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_members_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- join_requests: a student asks to join a team, the team leader decides.
-- One row per (team, student); a rejected student may ask again and the
-- existing row is set back to PENDING.
-- ---------------------------------------------------------------------
CREATE TABLE join_requests (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    team_id    BIGINT      NOT NULL,
    student_id BIGINT      NOT NULL,
    message    VARCHAR(500) NULL,
    status     ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at DATETIME    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_requests_team_student (team_id, student_id),
    KEY idx_requests_status (status),
    CONSTRAINT fk_requests_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_requests_student FOREIGN KEY (student_id) REFERENCES users (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- invitations: a team leader invites a student, the student accepts/declines.
-- ---------------------------------------------------------------------
CREATE TABLE invitations (
    id         BIGINT    NOT NULL AUTO_INCREMENT,
    team_id    BIGINT    NOT NULL,
    student_id BIGINT    NOT NULL,
    invited_by BIGINT    NOT NULL,
    status     ENUM('PENDING','ACCEPTED','DECLINED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at DATETIME  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_invitations_team_student (team_id, student_id),
    KEY idx_invitations_student (student_id),
    CONSTRAINT fk_invitations_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_invitations_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_invitations_inviter FOREIGN KEY (invited_by) REFERENCES users (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- allocation_runs: audit trail of random allocation runs (feature 7).
-- ---------------------------------------------------------------------
CREATE TABLE allocation_runs (
    id                  BIGINT    NOT NULL AUTO_INCREMENT,
    project_id          BIGINT    NOT NULL,
    run_by              BIGINT    NOT NULL,
    run_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    students_allocated  INT       NOT NULL DEFAULT 0,
    students_unassigned INT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_runs_project (project_id),
    CONSTRAINT fk_runs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_runs_user FOREIGN KEY (run_by) REFERENCES users (id)
) ENGINE = InnoDB;
