package com.letsteam.service;

import com.letsteam.dao.JdbcUserDao;
import com.letsteam.dao.UserDao;
import com.letsteam.model.Role;
import com.letsteam.model.User;
import com.letsteam.util.PasswordUtil;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Business rules for accounts: student registration and login.
 *
 * <p>The servlets only read request parameters and choose a JSP; all checking happens
 * here, so the same rules apply to the web pages and to the unit tests.</p>
 */
public class AuthService {

    /** Minimum password length used by the registration form. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 190;

    private final UserDao userDao;

    /** Production constructor: uses the real JDBC DAO. */
    public AuthService() {
        this(new JdbcUserDao());
    }

    /** Test constructor: any {@link UserDao} implementation can be passed in. */
    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * Validates the registration form and creates a new <b>student</b> account.
     *
     * <p>There is deliberately no role parameter: this method can only create students,
     * so the teacher role cannot be self-registered. Teacher accounts come from
     * {@code db/seed.sql}.</p>
     *
     * @throws ValidationException when a field is missing or invalid; the exception
     *                             holds one message per invalid field
     */
    public User registerStudent(String fullName, String email, String password, String confirmPassword)
            throws ValidationException {

        Map<String, String> errors = new LinkedHashMap<>();

        String name = fullName == null ? "" : fullName.trim();
        String mail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        if (name.isEmpty()) {
            errors.put("fullName", "Please enter your full name.");
        } else if (name.length() > MAX_NAME_LENGTH) {
            errors.put("fullName", "The name must be at most " + MAX_NAME_LENGTH + " characters.");
        }

        if (mail.isEmpty()) {
            errors.put("email", "Please enter your email address.");
        } else if (mail.length() > MAX_EMAIL_LENGTH) {
            errors.put("email", "The email address is too long.");
        } else if (!EMAIL_PATTERN.matcher(mail).matches()) {
            errors.put("email", "Please enter a valid email address, for example name@example.com.");
        } else if (userDao.emailExists(mail)) {
            errors.put("email", "An account with this email address already exists.");
        }

        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            errors.put("password", "The password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        } else if (!password.equals(confirmPassword)) {
            errors.put("confirmPassword", "The two passwords do not match.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = new User();
        user.setFullName(name);
        user.setEmail(mail);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setRole(Role.STUDENT);

        long id = userDao.insert(user);
        user.setId(id);
        return user;
    }

    /**
     * Checks the credentials of a teacher or a student.
     *
     * @return the account when the email exists and the password matches,
     *         otherwise an empty result (the caller shows one generic message)
     */
    public Optional<User> login(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        String mail = email.trim().toLowerCase(Locale.ROOT);
        if (mail.isEmpty() || password.isEmpty()) {
            return Optional.empty();
        }
        return userDao.findByEmail(mail)
                .filter(user -> PasswordUtil.verify(password, user.getPasswordHash()));
    }
}
