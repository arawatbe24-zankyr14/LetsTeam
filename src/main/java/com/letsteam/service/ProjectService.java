package com.letsteam.service;

import com.letsteam.dao.JdbcProjectDao;
import com.letsteam.dao.ProjectDao;
import com.letsteam.model.Project;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Business rules for projects: validation of the teacher's form and the queries
 * used by the teacher page and the student project list.
 */
public class ProjectService {

    public static final int MAX_TITLE_LENGTH = 150;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;
    public static final int MAX_TEAM_SIZE = 20;

    private final ProjectDao projectDao;

    /** Production constructor: uses the real JDBC DAO. */
    public ProjectService() {
        this(new JdbcProjectDao());
    }

    /** Test constructor. */
    public ProjectService(ProjectDao projectDao) {
        this.projectDao = projectDao;
    }

    /**
     * Validates the submitted form values and stores a new project.
     *
     * @throws ValidationException with one message per invalid field
     */
    public Project create(long teacherId, String title, String description, String deadline,
                          String minTeamSize, String maxTeamSize) throws ValidationException {

        Map<String, String> errors = new LinkedHashMap<>();

        String cleanTitle = title == null ? "" : title.trim();
        String cleanDescription = description == null ? "" : description.trim();

        if (cleanTitle.isEmpty()) {
            errors.put("title", "Please enter a project title.");
        } else if (cleanTitle.length() > MAX_TITLE_LENGTH) {
            errors.put("title", "The title must be at most " + MAX_TITLE_LENGTH + " characters.");
        }

        if (cleanDescription.isEmpty()) {
            errors.put("description", "Please describe what the project is about.");
        } else if (cleanDescription.length() > MAX_DESCRIPTION_LENGTH) {
            errors.put("description", "The description must be at most " + MAX_DESCRIPTION_LENGTH + " characters.");
        }

        LocalDate parsedDeadline = null;
        if (deadline == null || deadline.isBlank()) {
            errors.put("deadline", "Please choose a deadline.");
        } else {
            try {
                parsedDeadline = LocalDate.parse(deadline.trim());
                if (parsedDeadline.isBefore(LocalDate.now())) {
                    errors.put("deadline", "The deadline must be today or a later date.");
                }
            } catch (DateTimeParseException e) {
                errors.put("deadline", "Please enter a valid date.");
            }
        }

        Integer min = parseTeamSize(minTeamSize, "minTeamSize", "minimum team size", errors);
        Integer max = parseTeamSize(maxTeamSize, "maxTeamSize", "maximum team size", errors);

        if (min != null && max != null && max < min) {
            errors.put("maxTeamSize", "The maximum team size cannot be smaller than the minimum.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Project project = new Project();
        project.setTeacherId(teacherId);
        project.setTitle(cleanTitle);
        project.setDescription(cleanDescription);
        project.setDeadline(parsedDeadline);
        project.setMinTeamSize(min);
        project.setMaxTeamSize(max);

        project.setId(projectDao.insert(project));
        return project;
    }

    /** Projects of one teacher, for the teacher's own page. */
    public List<Project> findForTeacher(long teacherId) {
        return projectDao.findByTeacher(teacherId);
    }

    /** All projects, for the student browsing page. */
    public List<Project> findAll() {
        return projectDao.findAll();
    }

    /** One project by id, used by the team pages. */
    public Optional<Project> findById(long id) {
        return projectDao.findById(id);
    }

    /**
     * Reads a team size field.
     *
     * @return the number, or {@code null} when the field was invalid (the error is
     *         already in {@code errors})
     */
    private Integer parseTeamSize(String raw, String field, String label, Map<String, String> errors) {
        if (raw == null || raw.isBlank()) {
            errors.put(field, "Please enter the " + label + ".");
            return null;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < 1 || value > MAX_TEAM_SIZE) {
                errors.put(field, "The " + label + " must be between 1 and " + MAX_TEAM_SIZE + ".");
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            errors.put(field, "The " + label + " must be a whole number.");
            return null;
        }
    }
}
