package com.letsteam.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A project (a team assignment) created by a teacher.
 *
 * <p>A project has a deadline and a minimum / maximum team size. Students choose a
 * project and then form teams whose size must stay inside those limits.</p>
 */
public class Project {

    private long id;
    private long teacherId;
    private String teacherName;
    private String title;
    private String description;
    private LocalDate deadline;
    private int minTeamSize;
    private int maxTeamSize;
    /** {@code OPEN} while teams may be created and joined, otherwise {@code CLOSED}. */
    private String status = "OPEN";
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(long teacherId) {
        this.teacherId = teacherId;
    }

    /** Full name of the teacher, filled in by the DAO with a JOIN. */
    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public int getMinTeamSize() {
        return minTeamSize;
    }

    public void setMinTeamSize(int minTeamSize) {
        this.minTeamSize = minTeamSize;
    }

    public int getMaxTeamSize() {
        return maxTeamSize;
    }

    public void setMaxTeamSize(int maxTeamSize) {
        this.maxTeamSize = maxTeamSize;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /** True while students may still create teams and request to join. */
    public boolean isOpen() {
        return "OPEN".equals(status);
    }

    /** True when the deadline is before today. */
    public boolean isPastDeadline() {
        return deadline != null && deadline.isBefore(LocalDate.now());
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
