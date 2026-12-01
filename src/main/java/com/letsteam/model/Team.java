package com.letsteam.model;

import java.time.LocalDateTime;

/**
 * A student team inside one project.
 *
 * <p>The leader is also stored in {@code team_members}, so the leader always counts
 * as the first member of the team.</p>
 */
public class Team {

    private long id;
    private long projectId;
    private String projectTitle;
    private String name;
    private long leaderId;
    private String leaderName;
    private int memberCount;
    private int maxTeamSize;
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getProjectId() {
        return projectId;
    }

    public void setProjectId(long projectId) {
        this.projectId = projectId;
    }

    /** Title of the project, filled in by the DAO with a JOIN. */
    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(long leaderId) {
        this.leaderId = leaderId;
    }

    /** Full name of the team leader, filled in by the DAO with a JOIN. */
    public String getLeaderName() {
        return leaderName;
    }

    public void setLeaderName(String leaderName) {
        this.leaderName = leaderName;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public int getMaxTeamSize() {
        return maxTeamSize;
    }

    public void setMaxTeamSize(int maxTeamSize) {
        this.maxTeamSize = maxTeamSize;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** Seats still free in this team (never negative). */
    public int getFreeSeats() {
        return Math.max(0, maxTeamSize - memberCount);
    }

    /** True when the team already reached the maximum team size of its project. */
    public boolean isFull() {
        return memberCount >= maxTeamSize;
    }
}
