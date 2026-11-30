package com.letsteam.dao;

import com.letsteam.model.JoinRequest;

import java.util.List;
import java.util.Optional;

/**
 * Database operations for membership requests.
 *
 * <p>One request row covers the whole workflow: request, leader decision and
 * student confirmation. There is no separate invitation table.</p>
 */
public interface JoinRequestDao {

    /**
     * Stores a new request, or puts an older rejected / declined request of the same
     * student for the same team back to {@code PENDING}.
     */
    void createOrReset(long teamId, long studentId, String message);

    Optional<JoinRequest> findById(long id);

    Optional<JoinRequest> findByTeamAndStudent(long teamId, long studentId);

    /** The student's pending or approved request inside one project, newest first. */
    Optional<JoinRequest> findOpenForStudentAndProject(long studentId, long projectId);

    /** Requests that wait for the decision of a leader of one of their teams. */
    List<JoinRequest> findPendingForLeader(long leaderId);

    /** All requests of one student, newest first. */
    List<JoinRequest> findForStudent(long studentId);

    /**
     * Changes the status only when the row is still in {@code from}, so two people
     * cannot decide the same request twice.
     *
     * @return true when exactly one row was updated
     */
    boolean setStatus(long requestId, JoinRequest.Status from, JoinRequest.Status to);

    /**
     * Accepts an approved request: adds the student to the team and marks the request
     * {@code ACCEPTED} in one transaction, after checking the project is still open
     * and the team still has a free seat.
     *
     * @return true when the student became a member
     */
    boolean accept(long requestId, long studentId);
}
