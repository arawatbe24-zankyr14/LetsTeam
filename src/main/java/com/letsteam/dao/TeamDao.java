package com.letsteam.dao;

import com.letsteam.model.AllocationPlan;
import com.letsteam.model.Team;
import com.letsteam.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Database operations for teams and their members.
 *
 * <p>The interface keeps the service free of JDBC details, so it can be replaced by
 * a fake in tests.</p>
 */
public interface TeamDao {

    /**
     * Inserts a team and the membership row of its leader in one transaction, so a
     * team can never exist without its leader being a member.
     *
     * @return the generated team id
     */
    long createTeam(Team team);

    /** All teams of one project, with the current member count. */
    List<Team> findByProject(long projectId);

    /** All teams the student belongs to. */
    List<Team> findByStudent(long studentId);

    Optional<Team> findById(long id);

    /** The team of this student inside this project, if there is one. */
    Optional<Team> findTeamOfStudent(long studentId, long projectId);

    int countMembers(long teamId);

    /** Members of a team (the leader included), oldest membership first. */
    List<User> findMembers(long teamId);

    /** True when the project already has a team with this name. */
    boolean existsName(long projectId, String name);

    /**
     * Ids of the students that are registered in the application but belong to no team
     * of this project. They are the candidates of the random allocation.
     */
    List<Long> findUnassignedStudentIds(long projectId);

    /**
     * Writes a whole allocation plan in one transaction: the new teams with their
     * members and the students that fill free seats of existing teams.
     *
     * <p>If any row is refused by the database (for example because a student would be
     * in two teams of the same project) the whole run is rolled back, so a failed
     * allocation never leaves half-created teams behind.</p>
     */
    void saveAllocation(long projectId, AllocationPlan plan);
}
