package com.letsteam.model;

import java.time.LocalDateTime;

/**
 * One membership request: a student asks to join a team, the team leader decides
 * and then the student confirms.
 *
 * <p>There is only <strong>one</strong> row per (team, student) and it is reused for
 * the whole workflow:</p>
 * <pre>
 *   PENDING --leader approves--&gt; APPROVED --student accepts--&gt; ACCEPTED
 *      |                              |
 *      +--leader rejects--&gt; REJECTED   +--student declines--&gt; DECLINED
 * </pre>
 *
 * <p>A student who was rejected or who declined may ask again; the same row goes
 * back to {@code PENDING}.</p>
 */
public class JoinRequest {

    /** The status values stored in the {@code join_requests.status} column. */
    public enum Status {
        PENDING, APPROVED, REJECTED, ACCEPTED, DECLINED
    }

    private long id;
    private long teamId;
    private String teamName;
    private long projectId;
    private String projectTitle;
    private long studentId;
    private String studentName;
    private String message;
    private Status status = Status.PENDING;
    private LocalDateTime createdAt;
    private LocalDateTime decidedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getTeamId() {
        return teamId;
    }

    public void setTeamId(long teamId) {
        this.teamId = teamId;
    }

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }

    public long getProjectId() {
        return projectId;
    }

    public void setProjectId(long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    /** Full name of the student who asked to join, filled in by the DAO with a JOIN. */
    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    /** The leader still has to approve or reject this request. */
    public boolean isPending() {
        return status == Status.PENDING;
    }

    /** The leader approved; the student still has to accept or decline. */
    public boolean isApproved() {
        return status == Status.APPROVED;
    }
}
