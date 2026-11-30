<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${project.title}"/> - Teams - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/dashboard">Dashboard</a>
        <a href="${pageContext.request.contextPath}/projects">Projects</a>
        <a href="${pageContext.request.contextPath}/my-team">My team</a>
        <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
            <button type="submit" class="link-button">Log out</button>
        </form>
    </nav>
</header>

<main class="container">
    <p class="small"><a href="${pageContext.request.contextPath}/projects">All projects</a></p>
    <h1><c:out value="${project.title}"/></h1>
    <p class="lead"><c:out value="${project.description}"/></p>
    <p class="small">
        Teacher: <strong><c:out value="${project.teacherName}"/></strong><br>
        Deadline: <strong><c:out value="${project.deadline}"/></strong><br>
        Team size: <strong><c:out value="${project.minTeamSize}"/> - <c:out value="${project.maxTeamSize}"/></strong> students<br>
        Status: <span class="pill pill-${project.open ? 'open' : 'closed'}"><c:out value="${project.status}"/></span>
    </p>

    <c:if test="${param.created eq '1'}">
        <div class="alert success"><p>Your team was created. You are its leader and first member.</p></div>
    </c:if>
    <c:if test="${param.requested eq '1'}">
        <div class="alert success"><p>Your request was sent. The team leader will approve or reject it.</p></div>
    </c:if>

    <c:if test="${not empty errors}">
        <div class="alert error">
            <c:forEach var="entry" items="${errors}">
                <p><c:out value="${entry.value}"/></p>
            </c:forEach>
        </div>
    </c:if>

    <%-- The student may act only while not in a team and without an open request. --%>
    <c:set var="canAct" value="${empty myTeam and empty myRequest and project.open and not project.pastDeadline}"/>

    <c:if test="${not empty myTeam}">
        <div class="alert success">
            <p>You are a member of <strong><c:out value="${myTeam.name}"/></strong>.
                <a href="${pageContext.request.contextPath}/my-team">Open my team</a></p>
        </div>
    </c:if>
    <c:if test="${not empty myRequest}">
        <div class="alert success">
            <p>You already have a request for <strong><c:out value="${myRequest.teamName}"/></strong>
                with status <span class="pill pill-${fn:toLowerCase(myRequest.status)}"><c:out value="${myRequest.status}"/></span>.
                <a href="${pageContext.request.contextPath}/my-team">Open my team</a></p>
        </div>
    </c:if>
    <c:if test="${not project.open or project.pastDeadline}">
        <div class="alert error">
            <p>This project no longer accepts new teams or join requests.</p>
        </div>
    </c:if>

    <c:if test="${canAct}">
        <h2>Create a team</h2>
        <form class="form" method="post" action="${pageContext.request.contextPath}/teams">
            <input type="hidden" name="action" value="create">
            <input type="hidden" name="projectId" value="${project.id}">
            <label for="teamName">Team name</label>
            <input type="text" id="teamName" name="teamName" maxlength="100" required
                   value="<c:out value='${formTeamName}'/>">
            <c:if test="${not empty errors.teamName}">
                <p class="field-error"><c:out value="${errors.teamName}"/></p>
            </c:if>
            <p class="hint">You become the team leader and the first member of the team.</p>
            <div class="actions">
                <button type="submit" class="button">Create team</button>
            </div>
        </form>
    </c:if>

    <h2>Teams in this project</h2>
    <c:choose>
        <c:when test="${empty teams}">
            <p class="muted">No team has been created yet. You can be the first one.</p>
        </c:when>
        <c:otherwise>
            <div class="cards">
                <c:forEach var="team" items="${teams}">
                    <section class="card">
                        <h2><c:out value="${team.name}"/></h2>
                        <p class="muted small">Leader: <c:out value="${team.leaderName}"/></p>
                        <p class="small">
                            Members: <strong><c:out value="${team.memberCount}"/></strong>
                            of <c:out value="${team.maxTeamSize}"/>
                            &middot; free seats: <strong><c:out value="${team.freeSeats}"/></strong>
                        </p>

                        <c:choose>
                            <c:when test="${team.leaderId eq sessionScope.currentUser.id}">
                                <p><span class="pill pill-approved">Your team</span></p>
                            </c:when>
                            <c:when test="${team.full}">
                                <p><span class="pill pill-closed">Full</span></p>
                            </c:when>
                            <c:when test="${canAct}">
                                <form class="form compact" method="post"
                                      action="${pageContext.request.contextPath}/teams">
                                    <input type="hidden" name="action" value="join">
                                    <input type="hidden" name="projectId" value="${project.id}">
                                    <input type="hidden" name="teamId" value="${team.id}">
                                    <label for="message-${team.id}">Message (optional)</label>
                                    <textarea id="message-${team.id}" name="message" maxlength="500" rows="2"></textarea>
                                    <div class="actions">
                                        <button type="submit" class="button">Request to join</button>
                                    </div>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <p class="muted small">You cannot request this team right now.</p>
                            </c:otherwise>
                        </c:choose>
                    </section>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
