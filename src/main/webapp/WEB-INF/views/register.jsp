<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Register - LetsTeam</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<header class="topbar">
    <span class="brand">LetsTeam</span>
    <nav class="topnav">
        <a href="${pageContext.request.contextPath}/">Home</a>
        <a href="${pageContext.request.contextPath}/login">Log in</a>
    </nav>
</header>

<main class="container">
    <h1>Create a student account</h1>
    <p class="lead">
        Students register here. Teacher accounts are created by the department and
        cannot be self-registered.
    </p>

    <c:if test="${not empty errors}">
        <div class="alert error">
            <p>Please correct the fields marked below.</p>
        </div>
    </c:if>

    <form class="form" method="post" action="${pageContext.request.contextPath}/register">
        <label for="fullName">Full name</label>
        <input type="text" id="fullName" name="fullName" maxlength="100" required
               value="<c:out value='${fullName}'/>">
        <c:if test="${not empty errors.fullName}">
            <p class="field-error"><c:out value="${errors.fullName}"/></p>
        </c:if>

        <label for="email">Email address</label>
        <input type="email" id="email" name="email" maxlength="190" required
               value="<c:out value='${email}'/>">
        <c:if test="${not empty errors.email}">
            <p class="field-error"><c:out value="${errors.email}"/></p>
        </c:if>

        <label for="password">Password</label>
        <input type="password" id="password" name="password" minlength="8" required>
        <p class="hint">At least 8 characters.</p>
        <c:if test="${not empty errors.password}">
            <p class="field-error"><c:out value="${errors.password}"/></p>
        </c:if>

        <label for="confirmPassword">Repeat password</label>
        <input type="password" id="confirmPassword" name="confirmPassword" minlength="8" required>
        <c:if test="${not empty errors.confirmPassword}">
            <p class="field-error"><c:out value="${errors.confirmPassword}"/></p>
        </c:if>

        <div class="actions">
            <button type="submit" class="button">Create account</button>
            <a class="button secondary" href="${pageContext.request.contextPath}/login">I already have an account</a>
        </div>
    </form>
</main>

<footer class="footer">
    <span>LetsTeam - Java 21 &middot; Jakarta Servlets and JSP &middot; JDBC &middot; MySQL &middot; Tomcat 10.1</span>
</footer>

</body>
</html>
