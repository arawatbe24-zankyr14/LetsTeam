<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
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
    <h1>Something went wrong</h1>

    <div class="alert error">
        <p>
            Status code:
            <c:out value="${requestScope['jakarta.servlet.error.status_code']}"/>
        </p>
        <p class="muted small">
            The requested page could not be shown. Please go back and try again.
        </p>
    </div>

    <p><a class="button" href="${pageContext.request.contextPath}/home">Back to home page</a></p>
</main>

<footer class="footer">
    <span>LetsTeam</span>
</footer>

</body>
</html>
