<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Projects - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/dashboard">Dashboard</a>
        <a href="${pageContext.request.contextPath}/projects">Projects</a>
        <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
            <button type="submit" class="link-button">Log out</button>
        </form>
    </nav>
</header>

<main class="container">
    <h1>Available projects</h1>
    <p class="lead">
                        <p class="lead small">
                            These are the projects published by your teachers. Open a project to create
                            a team or to request to join an existing one.
                        </p>
    </p>

    <c:choose>
        <c:when test="${empty projects}">
            <p class="muted">No projects have been published yet. Please check again later.</p>
        </c:when>
        <c:otherwise>
            <div class="cards">
                <c:forEach var="project" items="${projects}">
                    <section class="card">
                        <h2><c:out value="${project.title}"/></h2>
                        <p><c:out value="${project.description}"/></p>
                        <p class="muted small">
                            Teacher: <c:out value="${project.teacherName}"/>
                        </p>
                        <p class="small">
                            Deadline: <strong><c:out value="${project.deadline}"/></strong><br>
                            Team size: <strong><c:out value="${project.minTeamSize}"/> - <c:out value="${project.maxTeamSize}"/></strong> students
                        </p>
                        <p>
                            <a class="button" href="${pageContext.request.contextPath}/teams?projectId=${project.id}">Open teams</a>
                        </p>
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
