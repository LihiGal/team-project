package data_access;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates the shared Phase 1 tables at startup. */
public final class SchemaInitializer {
    private final SqliteConnectionProvider connections;

    public SchemaInitializer(SqliteConnectionProvider connections) {
        this.connections = connections;
    }

    public void initialize() throws SQLException {
        try (Connection connection = connections.openConnection();
             Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        username TEXT PRIMARY KEY NOT NULL,
                        password_hash TEXT NOT NULL,
                        salt TEXT
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS runs (
                        run_id TEXT PRIMARY KEY NOT NULL,
                        username TEXT NOT NULL REFERENCES users(username),
                        status TEXT NOT NULL,
                        started_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS game_saves (
                        run_id TEXT PRIMARY KEY NOT NULL REFERENCES runs(run_id),
                        day INTEGER NOT NULL CHECK (day BETWEEN 1 AND 7),
                        energy INTEGER NOT NULL CHECK (energy BETWEEN 0 AND 100),
                        sanity INTEGER NOT NULL CHECK (sanity BETWEEN 0 AND 100),
                        academic_survival INTEGER NOT NULL CHECK (academic_survival BETWEEN 0 AND 100),
                        money INTEGER NOT NULL CHECK (money >= 0),
                        current_location_id TEXT,
                        saved_order INTEGER NOT NULL
                    )
                    """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS runs_by_username ON runs(username)");
            addRunColumn(statement, "days_survived", "INTEGER NOT NULL DEFAULT 0");
            addRunColumn(statement, "final_energy", "INTEGER");
            addRunColumn(statement, "final_sanity", "INTEGER");
            addRunColumn(statement, "final_academic_survival", "INTEGER");
            addRunColumn(statement, "final_money", "INTEGER");
            addRunColumn(statement, "grade_letter", "TEXT");
            addRunColumn(statement, "finished_at", "INTEGER");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS inventory_items (
                        run_id TEXT NOT NULL REFERENCES runs(run_id),
                        slot INTEGER NOT NULL,
                        item_id TEXT NOT NULL,
                        PRIMARY KEY (run_id, slot)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS picked_up_today (
                        run_id TEXT NOT NULL REFERENCES runs(run_id),
                        item_id TEXT NOT NULL,
                        PRIMARY KEY (run_id, item_id)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS event_log (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        run_id TEXT NOT NULL REFERENCES runs(run_id),
                        day INTEGER NOT NULL,
                        source TEXT NOT NULL,
                        message TEXT NOT NULL,
                        energy_delta INTEGER NOT NULL,
                        sanity_delta INTEGER NOT NULL,
                        academic_delta INTEGER NOT NULL,
                        money_delta INTEGER NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS day_summaries (
                        run_id TEXT NOT NULL REFERENCES runs(run_id),
                        day INTEGER NOT NULL,
                        weather TEXT NOT NULL,
                        energy INTEGER NOT NULL,
                        sanity INTEGER NOT NULL,
                        academic_survival INTEGER NOT NULL,
                        money INTEGER NOT NULL,
                        PRIMARY KEY (run_id, day)
                    )
                    """);
            addSaveColumn(statement, "save_name", "TEXT NOT NULL DEFAULT ''");
            addSaveColumn(statement, "saved_at", "INTEGER");
            addSaveColumn(statement, "remaining_time_blocks",
                    "INTEGER NOT NULL DEFAULT 3 CHECK (remaining_time_blocks BETWEEN 0 AND 3)");
            connection.commit();
        }
    }

    private void addSaveColumn(Statement statement, String name, String definition) throws SQLException {
        try (var columns = statement.executeQuery("PRAGMA table_info(game_saves)")) {
            while (columns.next()) {
                if (name.equals(columns.getString("name"))) {
                    return;
                }
            }
        }
        statement.executeUpdate("ALTER TABLE game_saves ADD COLUMN " + name + " " + definition);
    }

    private void addRunColumn(Statement statement, String name, String definition) throws SQLException {
        try (var columns = statement.executeQuery("PRAGMA table_info(runs)")) {
            while (columns.next()) {
                if (name.equals(columns.getString("name"))) return;
            }
        }
        statement.executeUpdate("ALTER TABLE runs ADD COLUMN " + name + " " + definition);
    }
}
