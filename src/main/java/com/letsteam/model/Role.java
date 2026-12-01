package com.letsteam.model;

/**
 * The two kinds of users in LetsTeam.
 *
 * <p>Teachers are created by the seed script only; students register
 * through the registration form.</p>
 */
public enum Role {
    TEACHER("Teacher"),
    STUDENT("Student");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
