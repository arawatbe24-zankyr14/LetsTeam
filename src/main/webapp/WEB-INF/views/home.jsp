<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>LetsTeam - Student Project Team Management</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <c:choose>
            <c:when test="${not empty sessionScope.currentUser}">
                <a href="${pageContext.request.contextPath}/dashboard">Dashboard</a>
                <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
                    <button type="submit" class="link-button">Log out</button>
                </form>
            </c:when>
            <c:otherwise>
                <a href="${pageContext.request.contextPath}/login">Log in</a>
                <a href="${pageContext.request.contextPath}/register">Register</a>
            </c:otherwise>
        </c:choose>
        <a href="${pageContext.request.contextPath}/status">Database status</a>
    </nav>
</header>

<main class="container">
    <h1>Student Project Team Management System</h1>
    <p class="lead">
        LetsTeam lets teachers publish project topics with a deadline and team size limits,
        and lets students form valid teams for those projects.
    </p>

    <div class="cards">
        <section class="card">
            <h2>Teachers</h2>
            <p>
                Create projects with a description, a deadline and minimum / maximum team sizes,
                then monitor which students are in which team.
            </p>
            <p class="muted">
                Teacher accounts are created by the department. The demo account is
                <code>teacher@letsteam.edu</code>.
            </p>
        </section>

        <section class="card">
            <h2>Students</h2>
            <p>
                Browse projects, create a team, ask to join an existing team, answer join requests,
                and get allocated into a team automatically if you are still unassigned.
            </p>
            <p class="muted">
                Student accounts are created with the
                <a href="${pageContext.request.contextPath}/register">registration form</a>.
            </p>
        </section>
    </div>

    <p class="muted small">
        Build status: Phase 1 - registration, login and session handling.
    </p>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
