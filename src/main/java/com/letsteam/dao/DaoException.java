package com.letsteam.dao;

/**
 * Unchecked exception used by the DAO layer.
 *
 * <p>JDBC forces us to catch {@link java.sql.SQLException} everywhere. Instead of
 * repeating that in every servlet, the DAO wraps it once in this exception and the
 * servlet lets it bubble up to the error page. This keeps the controller code short
 * and readable.</p>
 */
public class DaoException extends RuntimeException {

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
