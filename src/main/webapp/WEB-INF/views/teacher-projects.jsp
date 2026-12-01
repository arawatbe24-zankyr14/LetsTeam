<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>My projects - LetsTeam</title>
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
    <h1>My projects</h1>
    <p class="lead">
        Create a project with a description, a deadline and the minimum and maximum
        team size. Students can browse it as soon as it is saved. "Allocate" fills the
        free seats of the existing teams and groups the remaining students into new teams.
    </p>

    <c:if test="${param.created eq '1'}">
        <div class="alert success">
            <p>The project was created.</p>
        </div>
    </c:if>

    <c:if test="${not empty param.allocated}">
        <div class="alert success">
            <p>
                Random allocation finished:
                <strong><c:out value="${param.allocated}"/></strong> student(s) placed,
                <strong><c:out value="${param.teams}"/></strong> new team(s) created,
                <strong><c:out value="${param.unassigned}"/></strong> student(s) could not be placed.
            </p>
        </div>
    </c:if>

    <c:if test="${not empty allocationError}">
        <div class="alert error">
            <p><c:out value="${allocationError}"/></p>
        </div>
    </c:if>

    <c:if test="${not empty errors}">
        <div class="alert error">
            <p>Please correct the fields marked below.</p>
        </div>
    </c:if>

    <form class="form" method="post" action="${pageContext.request.contextPath}/teacher/projects">
        <label for="title">Title</label>
        <input type="text" id="title" name="title" maxlength="150" required
               value="<c:out value='${title}'/>">
        <c:if test="${not empty errors.title}">
            <p class="field-error"><c:out value="${errors.title}"/></p>
        </c:if>

        <label for="description">Description</label>
        <textarea id="description" name="description" maxlength="2000" required><c:out value="${description}"/></textarea>
        <c:if test="${not empty errors.description}">
            <p class="field-error"><c:out value="${errors.description}"/></p>
        </c:if>

        <label for="deadline">Deadline</label>
        <input type="date" id="deadline" name="deadline" required
               value="<c:out value='${deadline}'/>">
        <c:if test="${not empty errors.deadline}">
            <p class="field-error"><c:out value="${errors.deadline}"/></p>
        </c:if>

        <label for="minTeamSize">Minimum team size</label>
        <input type="number" id="minTeamSize" name="minTeamSize" min="1" max="20" required
               value="<c:out value='${minTeamSize}'/>">
        <c:if test="${not empty errors.minTeamSize}">
            <p class="field-error"><c:out value="${errors.minTeamSize}"/></p>
        </c:if>

        <label for="maxTeamSize">Maximum team size</label>
        <input type="number" id="maxTeamSize" name="maxTeamSize" min="1" max="20" required
               value="<c:out value='${maxTeamSize}'/>">
        <c:if test="${not empty errors.maxTeamSize}">
            <p class="field-error"><c:out value="${errors.maxTeamSize}"/></p>
        </c:if>

        <div class="actions">
            <button type="submit" class="button">Create project</button>
        </div>
    </form>

    <h2>Published projects</h2>
    <c:choose>
        <c:when test="${empty projects}">
            <p class="muted">You have not created any projects yet.</p>
        </c:when>
        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th>Title</th>
                    <th>Deadline</th>
                    <th>Team size</th>
                    <th>Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="project" items="${projects}">
                    <tr>
                        <td>
                            <strong><c:out value="${project.title}"/></strong>
                            <p class="muted small"><c:out value="${project.description}"/></p>
                        </td>
                        <td><c:out value="${project.deadline}"/></td>
                        <td><c:out value="${project.minTeamSize}"/> - <c:out value="${project.maxTeamSize}"/></td>
                        <td>
                            <a class="button"
                               href="${pageContext.request.contextPath}/teacher/teams?projectId=${project.id}">Teams</a>
                            <form class="inline-form" method="post"
                                  action="${pageContext.request.contextPath}/teacher/projects">
                                <input type="hidden" name="action" value="allocate">
                                <input type="hidden" name="projectId" value="${project.id}">
                                <button type="submit" class="button">Allocate</button>
                            </form>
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
