<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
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
        <a href="${pageContext.request.contextPath}/teacher/projects">My projects</a>
        <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
            <button type="submit" class="link-button">Log out</button>
        </form>
    </nav>
</header>

<main class="container">
    <p class="small"><a href="${pageContext.request.contextPath}/teacher/projects">All my projects</a></p>
    <h1><c:out value="${project.title}"/></h1>
    <p class="lead"><c:out value="${project.description}"/></p>
    <p class="small">
        Deadline: <strong><c:out value="${project.deadline}"/></strong><br>
        Team size: <strong><c:out value="${project.minTeamSize}"/> - <c:out value="${project.maxTeamSize}"/></strong> students<br>
        Status: <span class="pill pill-${project.open ? 'open' : 'closed'}"><c:out value="${project.status}"/></span>
    </p>

    <h2>Teams and members</h2>

    <c:choose>
        <c:when test="${empty teams}">
            <div class="alert">
                <p>This project has no teams yet. Students can create one, or you can use
                    "Allocate" on the project list to place unassigned students.</p>
            </div>
        </c:when>
        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th>Team</th>
                    <th>Leader</th>
                    <th>Members</th>
                    <th>Member names</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="team" items="${teams}">
                    <tr>
                        <td><strong><c:out value="${team.name}"/></strong></td>
                        <td><c:out value="${team.leaderName}"/></td>
                        <td>
                            <c:out value="${team.memberCount}"/> / <c:out value="${team.maxTeamSize}"/>
                            <c:choose>
                                <c:when test="${team.memberCount >= team.maxTeamSize}">
                                    <span class="pill pill-closed">full</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="pill pill-open"><c:out value="${team.maxTeamSize - team.memberCount}"/> free</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:forEach var="member" items="${membersByTeam[team.id]}" varStatus="status">
                                <c:out value="${member.fullName}"/><c:if test="${not status.last}">, </c:if>
                            </c:forEach>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</main>

<footer class="footer">
    LetsTeam - Java 21 · Jakarta Servlets and JSP · JDBC · MySQL · Tomcat 10.1
</footer>

</body>
</html>
