#!/bin/sh
#
# LetsTeam demo container.
#
# AppJet hosting does not provide a MySQL server, so this image carries its own
# MariaDB (drop-in compatible with MySQL for everything this project uses) and
# loads db/schema.sql + db/seed.sql the first time the container starts.
# The database lives inside the container, so a restart starts from the seed
# data again - that keeps the demo predictable.
#
# Then Tomcat 10.1 is started in the foreground on $PORT.
#
set -eu

DATA_DIR="${LETSTEAM_DB_DIR:-/home/app/mysql-data}"
SOCKET="${LETSTEAM_DB_SOCKET:-/tmp/mysqld.sock}"
DB_NAME="letsteam"
DB_USER="${LETSTEAM_DB_USER:-letsteam}"
DB_PASSWORD="${LETSTEAM_DB_PASSWORD:-letsteam_pw}"
HTTP_PORT="${PORT:-8080}"

start_db() {
    echo "==> Starting MariaDB (data: $DATA_DIR)"
    mariadbd \
        --datadir="$DATA_DIR" \
        --socket="$SOCKET" \
        --pid-file=/tmp/mysqld.pid \
        --port=3306 \
        --skip-networking=0 \
        --bind-address=127.0.0.1 \
        --skip-name-resolve \
        --performance-schema=OFF \
        --innodb-buffer-pool-size=64M \
        --key-buffer-size=16M \
        --max-connections=50 &
    DB_PID=$!
}

wait_for_db() {
    i=0
    while [ "$i" -lt 90 ]; do
        if mariadb-admin --socket="$SOCKET" -u root ping >/dev/null 2>&1; then
            echo "==> MariaDB is ready"
            return 0
        fi
        if ! kill -0 "$DB_PID" 2>/dev/null; then
            echo "ERROR: MariaDB exited during startup" >&2
            return 1
        fi
        i=$((i + 1))
        sleep 1
    done
    echo "ERROR: MariaDB did not become ready in time" >&2
    return 1
}

mkdir -p "$DATA_DIR"

if [ ! -d "$DATA_DIR/mysql" ]; then
    echo "==> First start: creating the database directory"
    if ! mariadb-install-db \
            --datadir="$DATA_DIR" \
            --auth-root-authentication-method=normal \
            --skip-test-db >/tmp/mariadb-install.log 2>&1; then
        cat /tmp/mariadb-install.log >&2
        exit 1
    fi

    start_db
    wait_for_db

    echo "==> Creating the application database user"
    mariadb --socket="$SOCKET" -u root <<SQL
CREATE USER IF NOT EXISTS '${DB_USER}'@'127.0.0.1' IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
SQL

    echo "==> Loading db/schema.sql"
    mariadb --socket="$SOCKET" -u root < /opt/letsteam/db/schema.sql

    echo "==> Loading db/seed.sql (demo teacher + sample projects)"
    mariadb --socket="$SOCKET" -u root < /opt/letsteam/db/seed.sql

    mariadb --socket="$SOCKET" -u root <<SQL
GRANT ALL PRIVILEGES ON ${DB_NAME}.* TO '${DB_USER}'@'127.0.0.1';
GRANT ALL PRIVILEGES ON ${DB_NAME}.* TO '${DB_USER}'@'localhost';
FLUSH PRIVILEGES;
SQL
    echo "==> Database ready"
else
    start_db
    wait_for_db
fi

# The JDBC driver talks TCP, so make sure the application user can really
# connect that way before Tomcat starts (a socket-only server would make every
# page fail with a database error).
echo "==> Checking the TCP connection used by the application"
if ! mariadb --protocol=TCP -h 127.0.0.1 -P 3306 -u "$DB_USER" -p"$DB_PASSWORD" \
        -e "SELECT 1" "$DB_NAME" >/dev/null 2>&1; then
    echo "ERROR: $DB_USER cannot connect to 127.0.0.1:3306/$DB_NAME over TCP" >&2
    exit 1
fi
echo "==> Database reachable over TCP"

# Tomcat listens on the port the hosting platform gives us.
echo "==> Starting Tomcat on port $HTTP_PORT"
sed -i "s/port=\"8080\"/port=\"${HTTP_PORT}\" address=\"0.0.0.0\"/" \
    "$CATALINA_HOME/conf/server.xml"

exec "$CATALINA_HOME/bin/catalina.sh" run
