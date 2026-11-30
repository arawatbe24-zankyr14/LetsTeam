<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>My team - LetsTeam</title>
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
    <h1>My team</h1>
    <p class="lead">
        Your teams, the requests you sent and the requests waiting for your decision
        as a team leader.
    </p>

    <c:if test="${param.done eq 'approved'}">
        <div class="alert success"><p>The request was approved and now waits for the student.</p></div>
    </c:if>
    <c:if test="${param.done eq 'rejected'}">
        <div class="alert success"><p>The request was rejected.</p></div>
    </c:if>
    <c:if test="${param.done eq 'accepted'}">
        <div class="alert success"><p>You joined the team.</p></div>
    </c:if>
    <c:if test="${param.done eq 'declined'}">
        <div class="alert success"><p>You declined the approved request.</p></div>
    </c:if>
    <c:if test="${not empty param.error}">
        <div class="alert error"><p><c:out value="${param.error}"/></p></div>
    </c:if>

    <h2>My teams</h2>
    <c:choose>
        <c:when test="${empty myTeams}">
            <p class="muted">
                You are not in a team yet. <a href="${pageContext.request.contextPath}/projects">Browse
                projects</a> to create a team or request to join one.
            </p>
        </c:when>
        <c:otherwise>
            <div class="cards">
                <c:forEach var="team" items="${myTeams}">
                    <section class="card">
                        <h2><c:out value="${team.name}"/></h2>
                        <p class="muted small">Project: <c:out value="${team.projectTitle}"/></p>
                        <p class="small">
                            Leader:
                            <strong><c:out value="${team.leaderName}"/></strong>
                            <c:if test="${team.leaderId eq sessionScope.currentUser.id}">
                                <span class="pill pill-approved">you</span>
                            </c:if>
                        </p>
                        <p class="small">
                            Members (<c:out value="${team.memberCount}"/> of <c:out value="${team.maxTeamSize}"/>):
                        </p>
                        <ul class="member-list">
                            <c:forEach var="member" items="${membersByTeam[team.id]}">
                                <li><c:out value="${member.fullName}"/></li>
                            </c:forEach>
                        </ul>
                        <p><a class="button secondary"
                              href="${pageContext.request.contextPath}/teams?projectId=${team.projectId}">Open project</a></p>
                    </section>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>

    <h2>Requests waiting for my decision</h2>
    <c:choose>
        <c:when test="${empty inbox}">
            <p class="muted">No student is waiting for your decision.</p>
        </c:when>
        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th>Student</th>
                    <th>Team</th>
                    <th>Message</th>
                    <th>Decision</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="request" items="${inbox}">
                    <tr>
                        <td><c:out value="${request.studentName}"/></td>
                        <td>
                            <c:out value="${request.teamName}"/>
                            <span class="muted small"><c:out value="${request.projectTitle}"/></span>
                        </td>
                        <td><c:out value="${empty request.message ? '-' : request.message}"/></td>
                        <td class="inline-actions">
                            <form method="post" action="${pageContext.request.contextPath}/requests">
                                <input type="hidden" name="action" value="approve">
                                <input type="hidden" name="requestId" value="${request.id}">
                                <button type="submit" class="button">Approve</button>
                            </form>
                            <form method="post" action="${pageContext.request.contextPath}/requests">
                                <input type="hidden" name="action" value="reject">
                                <input type="hidden" name="requestId" value="${request.id}">
                                <button type="submit" class="button secondary">Reject</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>

    <h2>Requests I sent</h2>
    <c:choose>
        <c:when test="${empty myRequests}">
            <p class="muted">You have not sent any request yet.</p>
        </c:when>
        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th>Project</th>
                    <th>Team</th>
                    <th>Status</th>
                    <th>Action</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="request" items="${myRequests}">
                    <tr>
                        <td><c:out value="${request.projectTitle}"/></td>
                        <td><c:out value="${request.teamName}"/></td>
                        <td>
                            <span class="pill pill-${fn:toLowerCase(request.status)}">
                                <c:out value="${request.status}"/></span>
                        </td>
                        <td class="inline-actions">
                            <c:choose>
                                <c:when test="${request.approved}">
                                    <form method="post" action="${pageContext.request.contextPath}/requests">
                                        <input type="hidden" name="action" value="accept">
                                        <input type="hidden" name="requestId" value="${request.id}">
                                        <button type="submit" class="button">Accept</button>
                                    </form>
                                    <form method="post" action="${pageContext.request.contextPath}/requests">
                                        <input type="hidden" name="action" value="decline">
                                        <input type="hidden" name="requestId" value="${request.id}">
                                        <button type="submit" class="button secondary">Decline</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <span class="muted small">-</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
