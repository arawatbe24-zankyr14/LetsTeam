package com.letsteam;

import com.letsteam.dao.JoinRequestDao;
import com.letsteam.dao.ProjectDao;
import com.letsteam.dao.TeamDao;
import com.letsteam.model.AllocationPlan;
import com.letsteam.model.AllocationResult;
import com.letsteam.model.JoinRequest;
import com.letsteam.model.Project;
import com.letsteam.model.Team;
import com.letsteam.model.User;
import com.letsteam.service.TeamService;
import com.letsteam.service.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the team formation rules.
 *
 * <p>All DAOs are replaced by in-memory fakes, so these tests check the business
 * rules only: who may do what, and which situation is refused. The real database
 * (constraints, transactions) is covered by {@link TeamWorkflowIntegrationTest}.</p>
 */
class TeamServiceTest {

    private static final long LEADER = 10L;
    private static final long STUDENT = 20L;
    private static final long OTHER = 30L;
    private static final long ANOTHER_STUDENT = 40L;
    private static final long TEACHER = 1L;

    private FakeTeamDao teamDao;
    private FakeJoinRequestDao requestDao;
    private FakeProjectDao projectDao;
    private TeamService service;

    @BeforeEach
    void setUp() {
        teamDao = new FakeTeamDao();
        requestDao = new FakeJoinRequestDao(teamDao);
        projectDao = new FakeProjectDao();
        service = new TeamService(teamDao, requestDao, projectDao);
    }

    // ------------------------------------------------------------------ team creation

    @Test
    @DisplayName("The creator of a team becomes its leader and first member")
    void createsTeamWithLeaderAsFirstMember() throws Exception {
        long projectId = openProject(4);

        Team team = service.createTeam(LEADER, projectId, "  Team Rocket  ");

        assertEquals("Team Rocket", team.getName());
        assertEquals(LEADER, team.getLeaderId());
        assertEquals(1, team.getMemberCount());
        assertEquals(3, team.getFreeSeats());
        assertEquals(1, teamDao.findByProject(projectId).size());
        assertTrue(teamDao.findMembers(team.getId()).stream()
                .anyMatch(member -> member.getId() == LEADER));
    }

    @Test
    @DisplayName("A blank team name is refused")
    void rejectsBlankTeamName() {
        long projectId = openProject(4);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(LEADER, projectId, "   "));

        assertTrue(error.getFieldErrors().containsKey("teamName"));
    }

    @Test
    @DisplayName("A student cannot create a second team in the same project")
    void rejectsSecondTeamInSameProject() throws Exception {
        long projectId = openProject(4);
        service.createTeam(LEADER, projectId, "First");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(LEADER, projectId, "Second"));

        assertTrue(error.getFieldErrors().containsKey("teamName"));
    }

    @Test
    @DisplayName("Two teams of one project cannot share a name")
    void rejectsDuplicateTeamName() throws Exception {
        long projectId = openProject(4);
        service.createTeam(LEADER, projectId, "Alpha");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(STUDENT, projectId, "alpha"));

        assertTrue(error.getFieldErrors().containsKey("teamName"));
    }

    @Test
    @DisplayName("A closed project refuses new teams")
    void rejectsClosedProject() {
        long projectId = openProject(4);
        projectDao.findById(projectId).orElseThrow().setStatus("CLOSED");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(LEADER, projectId, "Too late"));

        assertTrue(error.getFieldErrors().containsKey("project"));
    }

    @Test
    @DisplayName("A project whose deadline passed refuses new teams")
    void rejectsProjectPastDeadline() {
        long projectId = openProject(4);
        projectDao.findById(projectId).orElseThrow().setDeadline(LocalDate.now().minusDays(1));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(LEADER, projectId, "Too late"));

        assertTrue(error.getFieldErrors().containsKey("project"));
    }

    @Test
    @DisplayName("An unknown project is refused")
    void rejectsUnknownProject() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(LEADER, 999L, "Ghost"));

        assertTrue(error.getFieldErrors().containsKey("project"));
    }

    // ------------------------------------------------------------------ join requests

    @Test
    @DisplayName("A student can request to join a team with free seats")
    void storesJoinRequest() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();

        service.requestToJoin(STUDENT, teamId, "  I can do the database part  ");

        JoinRequest request = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow();
        assertTrue(request.isPending());
        assertEquals("I can do the database part", request.getMessage());
    }

    @Test
    @DisplayName("A leader cannot request to join their own team")
    void rejectsOwnTeamRequest() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.requestToJoin(LEADER, teamId, null));

        assertTrue(error.getFieldErrors().containsKey("team"));
    }

    @Test
    @DisplayName("A student already in a team of the project cannot request another team")
    void rejectsRequestWhenAlreadyInTeam() throws Exception {
        long projectId = openProject(4);
        service.createTeam(STUDENT, projectId, "Mine");
        long otherTeam = service.createTeam(LEADER, projectId, "Other").getId();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.requestToJoin(STUDENT, otherTeam, null));

        assertTrue(error.getFieldErrors().containsKey("team"));
    }

    @Test
    @DisplayName("A full team refuses new requests")
    void rejectsRequestWhenTeamFull() throws Exception {
        long projectId = openProject(2);
        long teamId = service.createTeam(LEADER, projectId, "Alpha").getId();
        teamDao.addMember(teamId, OTHER);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.requestToJoin(STUDENT, teamId, null));

        assertTrue(error.getFieldErrors().containsKey("team"));
    }

    @Test
    @DisplayName("A duplicate pending request is refused")
    void rejectsDuplicatePendingRequest() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.requestToJoin(STUDENT, teamId, null));

        assertTrue(error.getFieldErrors().containsKey("team"));
    }

    // ----------------------------------------------------------- leader decisions

    @Test
    @DisplayName("Only the team leader can approve or reject a request")
    void onlyLeaderCanDecide() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();

        ValidationException notLeader = assertThrows(ValidationException.class,
                () -> service.approve(STUDENT, requestId));
        assertTrue(notLeader.getFieldErrors().containsKey("request"));

        ValidationException notLeaderReject = assertThrows(ValidationException.class,
                () -> service.reject(OTHER, requestId));
        assertTrue(notLeaderReject.getFieldErrors().containsKey("request"));

        service.approve(LEADER, requestId);
        assertTrue(requestDao.findById(requestId).orElseThrow().isApproved());
    }

    @Test
    @DisplayName("A rejected request cannot be accepted and can be sent again")
    void rejectedRequestCannotBeAccepted() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();

        service.reject(LEADER, requestId);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.accept(STUDENT, requestId));
        assertTrue(error.getFieldErrors().containsKey("request"));

        // Asking again reuses the same row and sets it back to PENDING.
        service.requestToJoin(STUDENT, teamId, "Please reconsider");
        assertTrue(requestDao.findById(requestId).orElseThrow().isPending());
        assertEquals(1, requestDao.count());
    }

    @Test
    @DisplayName("Approving is refused when the team became full in the meantime")
    void approveRefusedWhenTeamFull() throws Exception {
        long projectId = openProject(2);
        long teamId = service.createTeam(LEADER, projectId, "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();

        teamDao.addMember(teamId, OTHER);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.approve(LEADER, requestId));
        assertTrue(error.getFieldErrors().containsKey("request"));
    }

    @Test
    @DisplayName("Approving is refused when the student joined another team meanwhile")
    void approveRefusedWhenStudentJoinedAnotherTeam() throws Exception {
        long projectId = openProject(4);
        long teamId = service.createTeam(LEADER, projectId, "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();

        service.createTeam(STUDENT, projectId, "My own team");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.approve(LEADER, requestId));
        assertTrue(error.getFieldErrors().containsKey("request"));
    }

    // --------------------------------------------------------- student confirmation

    @Test
    @DisplayName("An approved student accepts and becomes a team member")
    void acceptedStudentBecomesMember() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();
        service.approve(LEADER, requestId);

        service.accept(STUDENT, requestId);

        assertEquals(JoinRequest.Status.ACCEPTED,
                requestDao.findById(requestId).orElseThrow().getStatus());
        assertEquals(2, teamDao.countMembers(teamId));
        assertTrue(service.teamOf(STUDENT, projectDao.findAll().get(0).getId()).isPresent());
    }

    @Test
    @DisplayName("Only the addressed student can accept or decline")
    void onlyAddressedStudentCanConfirm() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();
        service.approve(LEADER, requestId);

        ValidationException accept = assertThrows(ValidationException.class,
                () -> service.accept(OTHER, requestId));
        assertTrue(accept.getFieldErrors().containsKey("request"));

        ValidationException decline = assertThrows(ValidationException.class,
                () -> service.decline(OTHER, requestId));
        assertTrue(decline.getFieldErrors().containsKey("request"));

        assertEquals(1, teamDao.countMembers(teamId));
    }

    @Test
    @DisplayName("Declining an approved request closes it without adding a member")
    void declinedRequestAddsNoMember() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();
        service.approve(LEADER, requestId);

        service.decline(STUDENT, requestId);

        assertEquals(JoinRequest.Status.DECLINED,
                requestDao.findById(requestId).orElseThrow().getStatus());
        assertEquals(1, teamDao.countMembers(teamId));
    }

    @Test
    @DisplayName("Accepting is refused when the team is full at that moment")
    void acceptRefusedWhenTeamFull() throws Exception {
        long projectId = openProject(2);
        long teamId = service.createTeam(LEADER, projectId, "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();
        service.approve(LEADER, requestId);

        teamDao.addMember(teamId, OTHER);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.accept(STUDENT, requestId));
        assertTrue(error.getFieldErrors().containsKey("request"));
        assertEquals(2, teamDao.countMembers(teamId));
    }

    @Test
    @DisplayName("A pending request cannot be accepted before the leader approves it")
    void acceptRequiresApproval() throws Exception {
        long teamId = service.createTeam(LEADER, openProject(4), "Alpha").getId();
        service.requestToJoin(STUDENT, teamId, null);
        long requestId = requestDao.findByTeamAndStudent(teamId, STUDENT).orElseThrow().getId();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.accept(STUDENT, requestId));

        assertTrue(error.getFieldErrors().containsKey("request"));
        assertEquals(1, teamDao.countMembers(teamId));
    }

    @Test
    @DisplayName("The leader sees only the pending requests of their own teams")
    void leaderInboxContainsOwnRequestsOnly() throws Exception {
        long projectId = openProject(4);
        long alpha = service.createTeam(LEADER, projectId, "Alpha").getId();
        long beta = service.createTeam(OTHER, projectId, "Beta").getId();
        service.requestToJoin(STUDENT, alpha, null);
        service.requestToJoin(ANOTHER_STUDENT, alpha, null);
        service.requestToJoin(STUDENT, beta, null);

        List<JoinRequest> inbox = service.pendingForLeader(LEADER);

        assertEquals(2, inbox.size());
        assertTrue(inbox.stream().allMatch(request -> request.getTeamId() == alpha));
    }

    // ------------------------------------------------------------------ test helpers

    // ------------------------------------------------------------ teacher team view

    @Test
    @DisplayName("The owner of a project sees its teams and their members")
    void ownerSeesTeamsAndMembers() throws Exception {
        long projectId = openProject(4);
        service.createTeam(LEADER, projectId, "Alpha");
        service.createTeam(ANOTHER_STUDENT, projectId, "Beta");

        List<Team> teams = service.findTeamsForTeacher(TEACHER, projectId);

        assertEquals(2, teams.size());
        for (Team team : teams) {
            assertEquals(1, service.members(team.getId()).size());
        }
    }

    @Test
    @DisplayName("Another teacher cannot see the teams of a project")
    void otherTeacherCannotSeeTeams() {
        long projectId = openProject(4);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.findTeamsForTeacher(ANOTHER_STUDENT, projectId));

        assertTrue(error.getFieldErrors().containsKey("project"));
    }

    @Test
    @DisplayName("A project that does not exist cannot be opened")
    void unknownProjectCannotBeOpened() {
        assertThrows(ValidationException.class, () -> service.findTeamsForTeacher(TEACHER, 9999L));
    }

    // ------------------------------------------------------------ random allocation

    @Test
    @DisplayName("Allocation fills the free seats of the existing teams first")
    void allocationFillsFreeSeatsFirst() throws Exception {
        long projectId = openProject(1, 4);
        Team existing = service.createTeam(LEADER, projectId, "Alpha"); // 1 of 4 seats used
        teamDao.candidates.addAll(List.of(101L, 102L, 103L, 104L));

        AllocationResult result = service.allocateRandomly(TEACHER, projectId);

        assertEquals(4, teamDao.countMembers(existing.getId()));
        assertEquals(4, result.getStudentsAllocated());
        assertEquals(1, result.getTeamsCreated());
        assertEquals(0, result.getStudentsUnassigned());
    }

    @Test
    @DisplayName("New teams stay between the minimum and maximum team size")
    void allocationKeepsTeamSizesValid() throws Exception {
        long projectId = openProject(2, 3);
        teamDao.candidates.addAll(List.of(101L, 102L, 103L, 104L, 105L));

        AllocationResult result = service.allocateRandomly(TEACHER, projectId);

        assertEquals(5, result.getStudentsAllocated());
        assertEquals(0, result.getStudentsUnassigned());
        for (Team team : teamDao.findByProject(projectId)) {
            int members = teamDao.countMembers(team.getId());
            assertTrue(members >= 2 && members <= 3, "invalid team size: " + members);
            // The leader of a new team is also its first member.
            assertTrue(teamDao.isMember(team.getId(), team.getLeaderId()));
        }
    }

    @Test
    @DisplayName("A group smaller than the minimum size stays unassigned")
    void allocationLeavesTooSmallGroupUnassigned() throws Exception {
        long projectId = openProject(3, 3);
        teamDao.candidates.addAll(List.of(101L, 102L, 103L, 104L));

        AllocationResult result = service.allocateRandomly(TEACHER, projectId);

        assertEquals(3, result.getStudentsAllocated());
        assertEquals(1, result.getStudentsUnassigned());
        assertEquals(1, result.getTeamsCreated());
    }

    @Test
    @DisplayName("Running the allocation twice does not place a student twice")
    void allocationIsNotRepeated() throws Exception {
        long projectId = openProject(2, 4);
        teamDao.candidates.addAll(List.of(101L, 102L, 103L));

        service.allocateRandomly(TEACHER, projectId);
        AllocationResult second = service.allocateRandomly(TEACHER, projectId);

        assertEquals(0, second.getStudentsAllocated());
        assertEquals(0, second.getTeamsCreated());
        assertEquals(1, teamDao.findByProject(projectId).size());
    }

    @Test
    @DisplayName("Only the teacher who owns the project may allocate")
    void allocationRefusesOtherTeacher() {
        long projectId = openProject(2, 4);
        teamDao.candidates.add(101L);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.allocateRandomly(999L, projectId));

        assertTrue(error.getFieldErrors().containsKey("project"));
        assertTrue(teamDao.findByProject(projectId).isEmpty());
    }

    @Test
    @DisplayName("A closed project refuses the allocation")
    void allocationRefusesClosedProject() {
        long projectId = project(2, 4, "CLOSED");
        teamDao.candidates.add(101L);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.allocateRandomly(TEACHER, projectId));

        assertTrue(error.getFieldErrors().containsKey("project"));
    }

    // -------------------------------------------------------------------- helpers

    private long openProject(int minTeamSize, int maxTeamSize) {
        return project(minTeamSize, maxTeamSize, "OPEN");
    }

    private long project(int minTeamSize, int maxTeamSize, String status) {
        Project project = new Project();
        project.setTeacherId(TEACHER);
        project.setTeacherName("Test Teacher");
        project.setTitle("Allocation project");
        project.setDescription("Created by TeamServiceTest");
        project.setDeadline(LocalDate.now().plusDays(30));
        project.setMinTeamSize(minTeamSize);
        project.setMaxTeamSize(maxTeamSize);
        project.setStatus(status);
        return projectDao.insert(project);
    }

    private long openProject(int maxTeamSize) {
        Project project = new Project();
        project.setTeacherId(TEACHER);
        project.setTeacherName("Test Teacher");
        project.setTitle("Test project");
        project.setDescription("Created by TeamServiceTest");
        project.setDeadline(LocalDate.now().plusDays(30));
        project.setMinTeamSize(1);
        project.setMaxTeamSize(maxTeamSize);
        project.setStatus("OPEN");
        return projectDao.insert(project);
    }

    /** In-memory teams and members. */
    private static class FakeTeamDao implements TeamDao {

        private final Map<Long, Team> teams = new LinkedHashMap<>();
        private final Map<Long, List<User>> members = new LinkedHashMap<>();
        private long nextId = 1;

        @Override
        public long createTeam(Team team) {
            long id = nextId++;
            team.setId(id);
            teams.put(id, team);
            List<User> teamMembers = new ArrayList<>();
            teamMembers.add(user(team.getLeaderId()));
            members.put(id, teamMembers);
            return id;
        }

        @Override
        public List<Team> findByProject(long projectId) {
            List<Team> result = new ArrayList<>();
            for (Team team : teams.values()) {
                if (team.getProjectId() == projectId) {
                    team.setMemberCount(countMembers(team.getId()));
                    result.add(team);
                }
            }
            return result;
        }

        @Override
        public List<Team> findByStudent(long studentId) {
            List<Team> result = new ArrayList<>();
            for (Team team : teams.values()) {
                if (isMember(team.getId(), studentId)) {
                    team.setMemberCount(countMembers(team.getId()));
                    result.add(team);
                }
            }
            return result;
        }

        @Override
        public Optional<Team> findById(long id) {
            Team team = teams.get(id);
            if (team != null) {
                team.setMemberCount(countMembers(id));
            }
            return Optional.ofNullable(team);
        }

        @Override
        public Optional<Team> findTeamOfStudent(long studentId, long projectId) {
            return teams.values().stream()
                    .filter(team -> team.getProjectId() == projectId)
                    .filter(team -> isMember(team.getId(), studentId))
                    .findFirst();
        }

        @Override
        public int countMembers(long teamId) {
            return members.getOrDefault(teamId, List.of()).size();
        }

        @Override
        public List<User> findMembers(long teamId) {
            return new ArrayList<>(members.getOrDefault(teamId, List.of()));
        }

        @Override
        public boolean existsName(long projectId, String name) {
            return teams.values().stream()
                    .anyMatch(team -> team.getProjectId() == projectId
                            && team.getName().equalsIgnoreCase(name));
        }

        /** Students the allocation may use; a test fills this list. */
        private final List<Long> candidates = new ArrayList<>();

        @Override
        public List<Long> findUnassignedStudentIds(long projectId) {
            List<Long> result = new ArrayList<>();
            for (Long studentId : candidates) {
                boolean alreadyInTeam = teams.values().stream()
                        .filter(team -> team.getProjectId() == projectId)
                        .anyMatch(team -> isMember(team.getId(), studentId));
                if (!alreadyInTeam) {
                    result.add(studentId);
                }
            }
            return result;
        }

        @Override
        public void saveAllocation(long projectId, AllocationPlan plan) {
            for (AllocationPlan.NewTeam newTeam : plan.getNewTeams()) {
                Team team = new Team();
                team.setProjectId(projectId);
                team.setName(newTeam.getName());
                team.setLeaderId(newTeam.getStudentIds().get(0));
                long teamId = createTeam(team);
                for (int i = 1; i < newTeam.getStudentIds().size(); i++) {
                    addMember(teamId, newTeam.getStudentIds().get(i));
                }
            }
            for (AllocationPlan.SeatFill fill : plan.getSeatFills()) {
                for (Long studentId : fill.getStudentIds()) {
                    addMember(fill.getTeamId(), studentId);
                }
            }
        }

        boolean isMember(long teamId, long studentId) {
            return members.getOrDefault(teamId, List.of()).stream()
                    .anyMatch(member -> member.getId() == studentId);
        }

        void addMember(long teamId, long studentId) {
            members.computeIfAbsent(teamId, key -> new ArrayList<>()).add(user(studentId));
        }

        private User user(long id) {
            User user = new User();
            user.setId(id);
            user.setFullName("User " + id);
            return user;
        }
    }

    /** In-memory join requests that follow the same status rules as the real DAO. */
    private static class FakeJoinRequestDao implements JoinRequestDao {

        private final Map<Long, JoinRequest> requests = new LinkedHashMap<>();
        private final FakeTeamDao teamDao;
        private long nextId = 1;

        FakeJoinRequestDao(FakeTeamDao teamDao) {
            this.teamDao = teamDao;
        }

        @Override
        public void createOrReset(long teamId, long studentId, String message) {
            Optional<JoinRequest> existing = findByTeamAndStudent(teamId, studentId);
            if (existing.isPresent()) {
                JoinRequest request = existing.get();
                request.setStatus(JoinRequest.Status.PENDING);
                request.setMessage(message);
                return;
            }
            JoinRequest request = new JoinRequest();
            request.setId(nextId++);
            request.setTeamId(teamId);
            request.setStudentId(studentId);
            request.setMessage(message);
            request.setStatus(JoinRequest.Status.PENDING);
            requests.put(request.getId(), request);
        }

        @Override
        public Optional<JoinRequest> findById(long id) {
            return Optional.ofNullable(requests.get(id));
        }

        @Override
        public Optional<JoinRequest> findByTeamAndStudent(long teamId, long studentId) {
            return requests.values().stream()
                    .filter(request -> request.getTeamId() == teamId)
                    .filter(request -> request.getStudentId() == studentId)
                    .findFirst();
        }

        @Override
        public Optional<JoinRequest> findOpenForStudentAndProject(long studentId, long projectId) {
            return requests.values().stream()
                    .filter(request -> request.getStudentId() == studentId)
                    .filter(request -> request.isPending() || request.isApproved())
                    .filter(request -> teamDao.teams.containsKey(request.getTeamId())
                            && teamDao.teams.get(request.getTeamId()).getProjectId() == projectId)
                    .findFirst();
        }

        @Override
        public List<JoinRequest> findPendingForLeader(long leaderId) {
            return requests.values().stream()
                    .filter(JoinRequest::isPending)
                    .filter(request -> {
                        Team team = teamDao.teams.get(request.getTeamId());
                        return team != null && team.getLeaderId() == leaderId;
                    })
                    .toList();
        }

        @Override
        public List<JoinRequest> findForStudent(long studentId) {
            return requests.values().stream()
                    .filter(request -> request.getStudentId() == studentId)
                    .toList();
        }

        @Override
        public boolean setStatus(long requestId, JoinRequest.Status from, JoinRequest.Status to) {
            JoinRequest request = requests.get(requestId);
            if (request == null || request.getStatus() != from) {
                return false;
            }
            request.setStatus(to);
            return true;
        }

        @Override
        public boolean accept(long requestId, long studentId) {
            JoinRequest request = requests.get(requestId);
            if (request == null || request.getStudentId() != studentId || !request.isApproved()) {
                return false;
            }
            Team team = teamDao.teams.get(request.getTeamId());
            if (team == null || teamDao.countMembers(team.getId()) >= team.getMaxTeamSize()) {
                return false;
            }
            teamDao.addMember(team.getId(), studentId);
            request.setStatus(JoinRequest.Status.ACCEPTED);
            return true;
        }

        int count() {
            return requests.size();
        }
    }

    /** In-memory projects. */
    private static class FakeProjectDao implements ProjectDao {

        private final List<Project> projects = new ArrayList<>();
        private long nextId = 1;

        @Override
        public long insert(Project project) {
            long id = nextId++;
            project.setId(id);
            projects.add(project);
            return id;
        }

        @Override
        public List<Project> findByTeacher(long teacherId) {
            return projects.stream().filter(project -> project.getTeacherId() == teacherId).toList();
        }

        @Override
        public List<Project> findAll() {
            return new ArrayList<>(projects);
        }

        @Override
        public Optional<Project> findById(long id) {
            return projects.stream().filter(project -> project.getId() == id).findFirst();
        }
    }
}
