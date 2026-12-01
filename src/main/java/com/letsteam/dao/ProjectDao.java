package com.letsteam.dao;

import com.letsteam.model.Project;

import java.util.List;
import java.util.Optional;

/**
 * Database operations for projects.
 *
 * <p>The interface keeps the servlets and the service independent of JDBC, so the
 * service can be tested with a simple fake DAO.</p>
 */
public interface ProjectDao {

    /** Inserts a project and returns the generated id. */
    long insert(Project project);

    /** All projects of one teacher, nearest deadline first. */
    List<Project> findByTeacher(long teacherId);

    /** All projects, nearest deadline first (what students browse). */
    List<Project> findAll();

    Optional<Project> findById(long id);
}
