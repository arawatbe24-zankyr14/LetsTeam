package com.letsteam.model;

/**
 * What one random allocation run did, so the teacher sees a clear report.
 */
public class AllocationResult {

    private final int studentsAllocated;
    private final int teamsCreated;
    private final int studentsUnassigned;

    public AllocationResult(int studentsAllocated, int teamsCreated, int studentsUnassigned) {
        this.studentsAllocated = studentsAllocated;
        this.teamsCreated = teamsCreated;
        this.studentsUnassigned = studentsUnassigned;
    }

    /** Students that were placed in a team, either existing or newly created. */
    public int getStudentsAllocated() {
        return studentsAllocated;
    }

    /** New teams that were created by this run. */
    public int getTeamsCreated() {
        return teamsCreated;
    }

    /** Students that could not be placed in a team of a valid size and stayed unassigned. */
    public int getStudentsUnassigned() {
        return studentsUnassigned;
    }
}
