<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Database status - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/home">Home</a>
    </nav>
</header>

<main class="container">
    <h1>Database status</h1>
    <p class="lead">This page checks the JDBC connection used by the application.</p>

    <c:choose>
        <c:when test="${not empty error}">
            <div class="alert error">
                <strong>Database connection failed.</strong>
                <p><c:out value="${error}"/></p>
                <p class="muted small">Check db.properties (url, user, password) and that the database server is running.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="alert success">
                <strong>Connected.</strong>
                <p><c:out value="${databaseInfo}"/></p>
            </div>
        </c:otherwise>
    </c:choose>

    <table class="table">
        <tbody>
        <tr>
            <th>JDBC URL</th>
            <td><c:out value="${dbUrl}"/></td>
        </tr>
        </tbody>
    </table>

    <h2>Tables</h2>
    <table class="table">
        <thead>
        <tr>
            <th>Table</th>
            <th>Rows</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="entry" items="${rowCounts}">
            <tr>
                <td><c:out value="${entry.key}"/></td>
                <td><c:out value="${entry.value}"/></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</main>

<footer class="footer">
    <span>LetsTeam - diagnostic page</span>
</footer>

</body>
</html>
