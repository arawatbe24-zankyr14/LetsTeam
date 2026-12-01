<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Dashboard - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/dashboard">Dashboard</a>
        <a href="${pageContext.request.contextPath}/status">Database status</a>
        <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
            <button type="submit" class="link-button">Log out</button>
        </form>
    </nav>
</header>

<main class="container">
    <h1>Welcome, <c:out value="${sessionScope.currentUser.fullName}"/></h1>
    <p class="lead">
        You are signed in as
        <span class="badge"><c:out value="${sessionScope.currentUser.role}"/></span>
        <c:out value="${sessionScope.currentUser.email}"/>
    </p>

    <div class="cards">
        <c:choose>
            <c:when test="${sessionScope.currentUser.teacher}">
                <section class="card">
                    <h2>Projects</h2>
                    <p>
                        Create projects with a description, a deadline and minimum / maximum
                        team sizes, then monitor the teams of every project.
                    </p>
                    <p><a class="button" href="${pageContext.request.contextPath}/teacher/projects">Open my projects</a></p>
                </section>
                <section class="card">
                    <h2>Team allocation</h2>
                    <p>Allocate students who are still unassigned into valid teams.</p>
                    <p class="muted small">This part is built in a later phase.</p>
                </section>
            </c:when>
            <c:otherwise>
                <section class="card">
                    <h2>Find a project</h2>
                    <p>Browse the project topics published by your teachers.</p>
                    <p><a class="button" href="${pageContext.request.contextPath}/projects">Browse projects</a></p>
                </section>
                <section class="card">
                    <h2>My team</h2>
                    <p>
                        Create a team, request to join an existing team and answer the requests
                        waiting for your decision as a team leader.
                    </p>
                    <p><a class="button" href="${pageContext.request.contextPath}/my-team">Open my team</a></p>
                </section>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
