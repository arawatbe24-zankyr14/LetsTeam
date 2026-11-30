package com.letsteam.service;

import com.letsteam.dao.JoinRequestDao;
import com.letsteam.dao.JdbcJoinRequestDao;
import com.letsteam.dao.JdbcProjectDao;
import com.letsteam.dao.JdbcTeamDao;
import com.letsteam.dao.ProjectDao;
import com.letsteam.dao.TeamDao;
import com.letsteam.model.JoinRequest;
import com.letsteam.model.Project;
import com.letsteam.model.Team;
import com.letsteam.model.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Business rules of team formation.
 *
 * <p>All rules live here, not in the servlets: one team per student per project, the
 * leader counts as a member, the maximum team size is never exceeded, only the leader
 * decides a request and only the addressed student confirms it. The DAOs only read and
 * write rows.</p>
 */
public class TeamService {

    public static final int MAX_TEAM_NAME_LENGTH = 100;
    public static final int MAX_MESSAGE_LENGTH = 500;

    private final TeamDao teamDao;
    private final JoinRequestDao requestDao;
    private final ProjectDao projectDao;

    /** Production constructor: uses the JDBC DAOs. */
    public TeamService() {
        this(new JdbcTeamDao(), new JdbcJoinRequestDao(), new JdbcProjectDao());
    }

    /** Constructor for tests, so a fake DAO can be used. */
    public TeamService(TeamDao teamDao, JoinRequestDao requestDao, ProjectDao projectDao) {
        this.teamDao = teamDao;
        this.requestDao = requestDao;
        this.projectDao = projectDao;
    }

    // ---------------------------------------------------------------- team creation

    /**
     * Creates a team in an open project. The creator becomes the leader and the first
     * member, and the team and its membership row are written in one transaction.
     */
    public Team createTeam(long studentId, long projectId, String rawName) throws ValidationException {
        Project project = requireProject(projectId);
        requireJoinable(project);

        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            throw invalid("teamName", "Please enter a team name.");
        }
        if (name.length() > MAX_TEAM_NAME_LENGTH) {
            throw invalid("teamName", "The team name can have at most "
                    + MAX_TEAM_NAME_LENGTH + " characters.");
        }
        if (teamDao.findTeamOfStudent(studentId, projectId).isPresent()) {
            throw invalid("teamName", "You are already in a team for this project.");
        }
        if (teamDao.existsName(projectId, name)) {
            throw invalid("teamName", "A team with this name already exists in this project.");
        }

        Team team = new Team();
        team.setProjectId(projectId);
        team.setProjectTitle(project.getTitle());
        team.setName(name);
        team.setLeaderId(studentId);
        team.setMaxTeamSize(project.getMaxTeamSize());

        long id = teamDao.createTeam(team);
        team.setId(id);
        team.setMemberCount(1);
        return team;
    }

    // --------------------------------------------------------------- join requests

    /** Stores a join request for an open project with a free seat. */
    public void requestToJoin(long studentId, long teamId, String rawMessage) throws ValidationException {
        Team team = requireTeam(teamId);
        Project project = requireProject(team.getProjectId());
        requireJoinable(project);

        if (team.getLeaderId() == studentId) {
            throw invalid("team", "You cannot request to join your own team.");
        }
        if (teamDao.findTeamOfStudent(studentId, project.getId()).isPresent()) {
            throw invalid("team", "You are already in a team for this project.");
        }
        if (teamDao.countMembers(teamId) >= project.getMaxTeamSize()) {
            throw invalid("team", "This team is already full.");
        }
        Optional<JoinRequest> existing = requestDao.findByTeamAndStudent(teamId, studentId);
        if (existing.isPresent() && (existing.get().isPending() || existing.get().isApproved())) {
            throw invalid("team", "You already have a request for this team.");
        }

        String message = rawMessage == null ? "" : rawMessage.trim();
        if (message.length() > MAX_MESSAGE_LENGTH) {
            throw invalid("message", "The message can have at most "
                    + MAX_MESSAGE_LENGTH + " characters.");
        }

        requestDao.createOrReset(teamId, studentId, message.isEmpty() ? null : message);
    }

    /** The team leader approves a pending request, which then waits for the student. */
    public void approve(long leaderId, long requestId) throws ValidationException {
        JoinRequest request = requireRequest(requestId);
        Team team = requireTeam(request.getTeamId());
        requireLeader(team, leaderId);
        requirePending(request);

        Project project = requireProject(team.getProjectId());
        requireJoinable(project);

        if (teamDao.findTeamOfStudent(request.getStudentId(), project.getId()).isPresent()) {
            throw invalid("request", "That student is already in a team for this project.");
        }
        if (teamDao.countMembers(team.getId()) >= project.getMaxTeamSize()) {
            throw invalid("request", "The team is already full, so this request cannot be approved.");
        }
        if (!requestDao.setStatus(requestId, JoinRequest.Status.PENDING, JoinRequest.Status.APPROVED)) {
            throw invalid("request", "This request was already decided.");
        }
    }

    /** The team leader rejects a pending request. */
    public void reject(long leaderId, long requestId) throws ValidationException {
        JoinRequest request = requireRequest(requestId);
        requireLeader(requireTeam(request.getTeamId()), leaderId);
        requirePending(request);

        if (!requestDao.setStatus(requestId, JoinRequest.Status.PENDING, JoinRequest.Status.REJECTED)) {
            throw invalid("request", "This request was already decided.");
        }
    }

    /** The addressed student accepts an approved request and becomes a member. */
    public void accept(long studentId, long requestId) throws ValidationException {
        JoinRequest request = requireRequest(requestId);
        requireOwnRequest(request, studentId);
        if (!request.isApproved()) {
            throw invalid("request", "Only an approved request can be accepted.");
        }

        Team team = requireTeam(request.getTeamId());
        Project project = requireProject(team.getProjectId());
        requireJoinable(project);

        if (teamDao.findTeamOfStudent(studentId, project.getId()).isPresent()) {
            throw invalid("request", "You are already in a team for this project.");
        }
        if (!requestDao.accept(requestId, studentId)) {
            throw invalid("request", "The team is already full, so you cannot join it.");
        }
    }

    /** The addressed student declines an approved request. */
    public void decline(long studentId, long requestId) throws ValidationException {
        JoinRequest request = requireRequest(requestId);
        requireOwnRequest(request, studentId);
        if (!request.isApproved()) {
            throw invalid("request", "Only an approved request can be declined.");
        }
        if (!requestDao.setStatus(requestId, JoinRequest.Status.APPROVED, JoinRequest.Status.DECLINED)) {
            throw invalid("request", "This request was already decided.");
        }
    }

    // --------------------------------------------------------------------- queries

    public List<Team> findTeams(long projectId) {
        return teamDao.findByProject(projectId);
    }

    /** Teams of one student, used by the "My team" page. */
    public List<Team> myTeams(long studentId) {
        return teamDao.findByStudent(studentId);
    }

    public List<User> members(long teamId) {
        return teamDao.findMembers(teamId);
    }

    public List<JoinRequest> myRequests(long studentId) {
        return requestDao.findForStudent(studentId);
    }

    public List<JoinRequest> pendingForLeader(long leaderId) {
        return requestDao.findPendingForLeader(leaderId);
    }

    public Optional<Team> teamOf(long studentId, long projectId) {
        return teamDao.findTeamOfStudent(studentId, projectId);
    }

    /** The student's pending or approved request inside one project. */
    public Optional<JoinRequest> openRequestOf(long studentId, long projectId) {
        return requestDao.findOpenForStudentAndProject(studentId, projectId);
    }

    public Optional<Project> findProject(long projectId) {
        return projectDao.findById(projectId);
    }

    // --------------------------------------------------------------------- helpers

    /** Teams can only be created or joined while the project is open and before its deadline. */
    private void requireJoinable(Project project) throws ValidationException {
        if (!project.isOpen()) {
            throw invalid("project", "This project is closed for new teams.");
        }
        if (project.isPastDeadline()) {
            throw invalid("project", "The deadline of this project has passed.");
        }
    }

    private void requireLeader(Team team, long userId) throws ValidationException {
        if (team.getLeaderId() != userId) {
            throw invalid("request", "Only the team leader can decide on this request.");
        }
    }

    private void requirePending(JoinRequest request) throws ValidationException {
        if (!request.isPending()) {
            throw invalid("request", "This request was already decided.");
        }
    }

    private void requireOwnRequest(JoinRequest request, long studentId) throws ValidationException {
        if (request.getStudentId() != studentId) {
            throw invalid("request", "This request belongs to another student.");
        }
    }

    private Project requireProject(long projectId) throws ValidationException {
        return projectDao.findById(projectId)
                .orElseThrow(() -> invalid("project", "That project does not exist any more."));
    }

    private Team requireTeam(long teamId) throws ValidationException {
        return teamDao.findById(teamId)
                .orElseThrow(() -> invalid("team", "That team does not exist any more."));
    }

    private JoinRequest requireRequest(long requestId) throws ValidationException {
        return requestDao.findById(requestId)
                .orElseThrow(() -> invalid("request", "That request does not exist any more."));
    }

    /** Builds an exception carrying one message for one form field. */
    private static ValidationException invalid(String field, String message) {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put(field, message);
        return new ValidationException(errors);
    }
}
