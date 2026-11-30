package com.letsteam.controller;

import com.letsteam.filter.AuthFilter;
import com.letsteam.model.Team;
import com.letsteam.model.User;
import com.letsteam.service.TeamService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Student area "My team": the teams the student belongs to, the requests the student
 * sent and the requests waiting for the student's decision as a team leader.
 */
@WebServlet(name = "myTeamServlet", urlPatterns = "/my-team")
public class MyTeamServlet extends HttpServlet {

    private final TeamService teamService = new TeamService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = currentUser(request);
        if (user == null || !user.isStudent()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only students have a team page.");
            return;
        }

        List<Team> myTeams = teamService.myTeams(user.getId());

        // Members of every team of the student, so the JSP can list them per team.
        Map<Long, List<User>> membersByTeam = new LinkedHashMap<>();
        for (Team team : myTeams) {
            membersByTeam.put(team.getId(), teamService.members(team.getId()));
        }

        request.setAttribute("myTeams", myTeams);
        request.setAttribute("membersByTeam", membersByTeam);
        request.setAttribute("myRequests", teamService.myRequests(user.getId()));
        request.setAttribute("inbox", teamService.pendingForLeader(user.getId()));

        request.getRequestDispatcher("/WEB-INF/views/my-team.jsp").forward(request, response);
    }

    /** The filter already guarantees a logged-in user. */
    private User currentUser(HttpServletRequest request) {
        return (User) request.getSession().getAttribute(AuthFilter.CURRENT_USER);
    }
}
