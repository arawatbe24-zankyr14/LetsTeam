<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
    Shared error page for 400, 403, 404, 500 and unexpected exceptions.
    The servlet message is only shown for client errors (400/403/404); for a 500 it
    could contain internal details, so a generic sentence is used instead.
--%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Error - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
</header>

<main class="container">
    <c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>

    <h1>
        <c:choose>
            <c:when test="${status == 400}">Bad request</c:when>
            <c:when test="${status == 403}">Access denied</c:when>
            <c:when test="${status == 404}">Page not found</c:when>
            <c:otherwise>Something went wrong</c:otherwise>
        </c:choose>
    </h1>

    <div class="alert error">
        <p>
            <c:choose>
                <c:when test="${status == 400}">The request was not valid. Please go back and check the form.</c:when>
                <c:when test="${status == 403}">You do not have permission to open this page.</c:when>
                <c:when test="${status == 404}">The page you asked for does not exist.</c:when>
                <c:otherwise>The request could not be completed. Please try again.</c:otherwise>
            </c:choose>
        </p>

        <c:if test="${(status == 400 or status == 403 or status == 404)
                      and not empty requestScope['jakarta.servlet.error.message']}">
            <p class="muted small"><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p>
        </c:if>

        <p class="muted small">Status code: <c:out value="${status}"/></p>
    </div>

    <p>
        <a class="button" href="${pageContext.request.contextPath}/home">Home page</a>
        <a class="button secondary" href="${pageContext.request.contextPath}/dashboard">Dashboard</a>
    </p>
</main>

<footer class="footer">
    <span>LetsTeam</span>
</footer>

</body>
</html>
