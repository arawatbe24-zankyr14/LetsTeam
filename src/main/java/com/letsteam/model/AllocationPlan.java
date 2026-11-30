package com.letsteam.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everything one random allocation run has to write to the database.
 *
 * <p>The service only builds this plan and the DAO saves it in one transaction. That
 * keeps the decision ("who goes where") separate from the SQL, and makes it easy to
 * test the decision without a database.</p>
 */
public class AllocationPlan {

    /** A group of students that fills free seats of a team that already exists. */
    public static class SeatFill {

        private final long teamId;
        private final List<Long> studentIds;

        SeatFill(long teamId, List<Long> studentIds) {
            this.teamId = teamId;
            this.studentIds = List.copyOf(studentIds);
        }

        public long getTeamId() {
            return teamId;
        }

        public List<Long> getStudentIds() {
            return studentIds;
        }
    }

    /** A new team; its first student becomes the leader and therefore a member. */
    public static class NewTeam {

        private final String name;
        private final List<Long> studentIds;

        NewTeam(String name, List<Long> studentIds) {
            this.name = name;
            this.studentIds = List.copyOf(studentIds);
        }

        public String getName() {
            return name;
        }

        public List<Long> getStudentIds() {
            return studentIds;
        }
    }

    private final List<SeatFill> seatFills = new ArrayList<>();
    private final List<NewTeam> newTeams = new ArrayList<>();

    /** Adds students to an existing team. An empty list is ignored. */
    public void addSeatFill(long teamId, List<Long> studentIds) {
        if (studentIds.isEmpty()) {
            return;
        }
        seatFills.add(new SeatFill(teamId, studentIds));
    }

    /** Adds a new team. The first student of the list becomes its leader. */
    public void addNewTeam(String name, List<Long> studentIds) {
        if (studentIds.isEmpty()) {
            throw new IllegalArgumentException("A new team needs at least one student");
        }
        newTeams.add(new NewTeam(name, studentIds));
    }

    public List<SeatFill> getSeatFills() {
        return Collections.unmodifiableList(seatFills);
    }

    public List<NewTeam> getNewTeams() {
        return Collections.unmodifiableList(newTeams);
    }

    /** True when the run has nothing to write, so the DAO can skip the transaction. */
    public boolean isEmpty() {
        return seatFills.isEmpty() && newTeams.isEmpty();
    }

    /** Number of students this plan would place in a team. */
    public int countStudents() {
        int count = 0;
        for (SeatFill fill : seatFills) {
            count += fill.getStudentIds().size();
        }
        for (NewTeam team : newTeams) {
            count += team.getStudentIds().size();
        }
        return count;
    }
}
