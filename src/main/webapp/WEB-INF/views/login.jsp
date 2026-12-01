<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Log in - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/">Home</a>
        <a href="${pageContext.request.contextPath}/register">Register</a>
    </nav>
</header>

<main class="container">
    <h1>Log in</h1>
    <p class="lead">Teachers and students use the same form.</p>

    <c:if test="${param.registered eq '1'}">
        <div class="alert success">
            <p>Your account was created. You can log in now.</p>
        </div>
    </c:if>

    <c:if test="${not empty error}">
        <div class="alert error">
            <p><c:out value="${error}"/></p>
        </div>
    </c:if>

    <form class="form" method="post" action="${pageContext.request.contextPath}/login">
        <input type="hidden" name="next" value="<c:out value='${param.next}'/>">

        <label for="email">Email address</label>
        <input type="email" id="email" name="email" maxlength="190" required
               value="<c:out value='${email}'/>">

        <label for="password">Password</label>
        <input type="password" id="password" name="password" required>

        <div class="actions">
            <button type="submit" class="button">Log in</button>
            <a class="button secondary" href="${pageContext.request.contextPath}/register">Create an account</a>
        </div>
    </form>

    <p class="muted small">
        Demo teacher account: <code>teacher@letsteam.edu</code> / <code>Teacher123!</code>
    </p>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
