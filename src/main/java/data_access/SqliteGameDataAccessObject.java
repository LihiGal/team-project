package data_access;

import entity.GameState;
import entity.GameStatus;
import entity.Player;
import entity.Inventory;
import entity.DaySummary;
import entity.EventRecord;
import entity.RunSummary;
import use_case.GamePersistenceException;
import use_case.SaveGameDataAccessInterface;
import use_case.SavedGameSummary;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.HashSet;
import use_case.TranscriptDataAccessInterface;

public final class SqliteGameDataAccessObject implements SaveGameDataAccessInterface, TranscriptDataAccessInterface {
    private static final String OWNED_SAVES = """
            SELECT game_saves.*, runs.status
            FROM game_saves JOIN runs USING (run_id)
            WHERE runs.username = ?
            """;
    private static final String RECENT_FIRST = " ORDER BY saved_at DESC, saved_order DESC";
    private final SqliteConnectionProvider connections;

    public SqliteGameDataAccessObject(SqliteConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public void save(String username, GameState game, String name) throws GamePersistenceException {
        try (Connection connection = connections.openConnection()) {
            connection.setAutoCommit(false);
            try {
                upsertRun(connection, username, game);
                upsertSnapshot(connection, game, name);
                replaceItems(connection, game);
                replaceTranscript(connection, game);
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new GamePersistenceException("Could not write the saved game", e);
        }
    }

    private void replaceItems(Connection connection, GameState game) throws SQLException {
        try (var deleteInventory = connection.prepareStatement("DELETE FROM inventory_items WHERE run_id = ?");
             var deletePicked = connection.prepareStatement("DELETE FROM picked_up_today WHERE run_id = ?")) {
            deleteInventory.setString(1, game.getRunId().toString());
            deleteInventory.executeUpdate();
            deletePicked.setString(1, game.getRunId().toString());
            deletePicked.executeUpdate();
        }
        try (var insert = connection.prepareStatement("INSERT INTO inventory_items(run_id, slot, item_id) VALUES (?, ?, ?)");
             var picked = connection.prepareStatement("INSERT INTO picked_up_today(run_id, item_id) VALUES (?, ?)")) {
            int slot = 0;
            for (String itemId : game.getInventory().getItemIds()) {
                insert.setString(1, game.getRunId().toString()); insert.setInt(2, slot++); insert.setString(3, itemId); insert.addBatch();
            }
            for (String itemId : game.getPickedUpToday()) {
                picked.setString(1, game.getRunId().toString()); picked.setString(2, itemId); picked.addBatch();
            }
            insert.executeBatch(); picked.executeBatch();
        }
    }

    private void replaceTranscript(Connection connection, GameState game) throws SQLException {
        try (var deleteEvents = connection.prepareStatement("DELETE FROM event_log WHERE run_id = ?");
             var deleteDays = connection.prepareStatement("DELETE FROM day_summaries WHERE run_id = ?")) {
            deleteEvents.setString(1, game.getRunId().toString());
            deleteEvents.executeUpdate();
            deleteDays.setString(1, game.getRunId().toString());
            deleteDays.executeUpdate();
        }
        try (var eventInsert = connection.prepareStatement("""
                INSERT INTO event_log(run_id, day, source, message, energy_delta, sanity_delta,
                                      academic_delta, money_delta) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """);
             var dayInsert = connection.prepareStatement("""
                INSERT INTO day_summaries(run_id, day, weather, energy, sanity,
                                          academic_survival, money) VALUES (?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (EventRecord event : game.getEventLog()) {
                eventInsert.setString(1, game.getRunId().toString());
                eventInsert.setInt(2, event.day());
                eventInsert.setString(3, event.source());
                eventInsert.setString(4, event.message());
                eventInsert.setInt(5, event.effects().getEnergyDelta());
                eventInsert.setInt(6, event.effects().getSanityDelta());
                eventInsert.setInt(7, event.effects().getAcademicDelta());
                eventInsert.setInt(8, event.effects().getMoneyDelta());
                eventInsert.addBatch();
            }
            for (DaySummary summary : game.getDaySummaries()) {
                dayInsert.setString(1, game.getRunId().toString());
                dayInsert.setInt(2, summary.day());
                dayInsert.setString(3, summary.weather());
                dayInsert.setInt(4, summary.energy());
                dayInsert.setInt(5, summary.sanity());
                dayInsert.setInt(6, summary.academicSurvival());
                dayInsert.setInt(7, summary.money());
                dayInsert.addBatch();
            }
            eventInsert.executeBatch();
            dayInsert.executeBatch();
        }
    }

    private void upsertRun(Connection connection, String username, GameState game) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO runs (run_id, username, status, days_survived, final_energy, final_sanity,
                                  final_academic_survival, final_money, grade_letter, finished_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(run_id) DO UPDATE SET status = excluded.status,
                    days_survived = excluded.days_survived, final_energy = excluded.final_energy,
                    final_sanity = excluded.final_sanity,
                    final_academic_survival = excluded.final_academic_survival,
                    final_money = excluded.final_money, grade_letter = excluded.grade_letter,
                    finished_at = excluded.finished_at
                WHERE runs.username = excluded.username
                """)) {
            Player player = game.getPlayer();
            boolean finished = game.getStatus() == GameStatus.WON || game.getStatus() == GameStatus.LOST;
            statement.setString(1, game.getRunId().toString());
            statement.setString(2, username);
            statement.setString(3, game.getStatus().name());
            statement.setInt(4, game.getDay());
            if (finished) {
                statement.setInt(5, player.getEnergy());
                statement.setInt(6, player.getSanity());
                statement.setInt(7, player.getAcademicSurvival());
                statement.setInt(8, player.getMoney());
                statement.setString(9, RunSummary.gradeFor(player.getAcademicSurvival()));
                statement.setLong(10, System.currentTimeMillis());
            } else {
                statement.setNull(5, java.sql.Types.INTEGER);
                statement.setNull(6, java.sql.Types.INTEGER);
                statement.setNull(7, java.sql.Types.INTEGER);
                statement.setNull(8, java.sql.Types.INTEGER);
                statement.setNull(9, java.sql.Types.VARCHAR);
                statement.setNull(10, java.sql.Types.INTEGER);
            }
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The run belongs to a different account");
            }
        }
    }

    private void upsertSnapshot(Connection connection, GameState game, String name) throws SQLException {
        // The run upsert already holds SQLite's write lock. Each successful save
        // gets a higher order even when two saves happen within the same millisecond.
        try (var statement = connection.prepareStatement("""
                INSERT INTO game_saves
                    (run_id, day, energy, sanity, academic_survival, money, current_location_id,
                     saved_order, save_name, saved_at, remaining_time_blocks)
                VALUES (?, ?, ?, ?, ?, ?, ?, (SELECT COALESCE(MAX(saved_order), 0) + 1 FROM game_saves), ?, ?, ?)
                ON CONFLICT(run_id) DO UPDATE SET
                    day = excluded.day, energy = excluded.energy, sanity = excluded.sanity,
                    academic_survival = excluded.academic_survival, money = excluded.money,
                    current_location_id = excluded.current_location_id, saved_order = excluded.saved_order,
                    saved_at = excluded.saved_at, remaining_time_blocks = excluded.remaining_time_blocks
                """)) {
            Player player = game.getPlayer();
            statement.setString(1, game.getRunId().toString());
            statement.setInt(2, game.getDay());
            statement.setInt(3, player.getEnergy());
            statement.setInt(4, player.getSanity());
            statement.setInt(5, player.getAcademicSurvival());
            statement.setInt(6, player.getMoney());
            statement.setString(7, game.getCurrentLocationId());
            statement.setString(8, name.isBlank() ? SavedGameSummary.defaultName(game.getRunId()) : name);
            statement.setLong(9, System.currentTimeMillis());
            statement.setInt(10, game.getRemainingTimeBlocks());
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<GameState> loadLatest(String username) throws GamePersistenceException {
        return readGame(username, OWNED_SAVES + RECENT_FIRST + " LIMIT 1", null);
    }

    @Override
    public Optional<GameState> load(String username, UUID runId) throws GamePersistenceException {
        return readGame(username, OWNED_SAVES + " AND game_saves.run_id = ?", runId);
    }

    private Optional<GameState> readGame(String username, String sql, UUID runId)
            throws GamePersistenceException {
        try (var connection = connections.openConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            if (runId != null) {
                statement.setString(2, runId.toString());
            }
            try (var row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                Player player = new Player(row.getInt("energy"), row.getInt("sanity"),
                        row.getInt("academic_survival"), row.getInt("money"));
                UUID savedRunId = UUID.fromString(row.getString("run_id"));
                Inventory inventory = new Inventory();
                var pickedUp = new HashSet<String>();
                List<EventRecord> events = new ArrayList<>();
                List<DaySummary> summaries = new ArrayList<>();
                try (var itemRows = connection.prepareStatement("SELECT item_id FROM inventory_items WHERE run_id = ? ORDER BY slot");
                     var pickedRows = connection.prepareStatement("SELECT item_id FROM picked_up_today WHERE run_id = ?")) {
                    itemRows.setString(1, savedRunId.toString());
                    try (var items = itemRows.executeQuery()) { while (items.next()) inventory.add(items.getString("item_id")); }
                    pickedRows.setString(1, savedRunId.toString());
                    try (var items = pickedRows.executeQuery()) { while (items.next()) pickedUp.add(items.getString("item_id")); }
                }
                try (var eventRows = connection.prepareStatement("SELECT * FROM event_log WHERE run_id = ? ORDER BY id");
                     var dayRows = connection.prepareStatement("SELECT * FROM day_summaries WHERE run_id = ? ORDER BY day")) {
                    eventRows.setString(1, savedRunId.toString());
                    try (var eventRow = eventRows.executeQuery()) {
                        while (eventRow.next()) {
                            events.add(new EventRecord(eventRow.getInt("day"), eventRow.getString("source"),
                                    eventRow.getString("message"), new entity.StatEffects(
                                    eventRow.getInt("energy_delta"), eventRow.getInt("sanity_delta"),
                                    eventRow.getInt("academic_delta"), eventRow.getInt("money_delta"))));
                        }
                    }
                    dayRows.setString(1, savedRunId.toString());
                    try (var dayRow = dayRows.executeQuery()) {
                        while (dayRow.next()) {
                            summaries.add(new DaySummary(dayRow.getInt("day"), dayRow.getString("weather"),
                                    dayRow.getInt("energy"), dayRow.getInt("sanity"),
                                    dayRow.getInt("academic_survival"), dayRow.getInt("money")));
                        }
                    }
                }
                return Optional.of(new GameState(savedRunId,
                        row.getInt("day"), player, row.getString("current_location_id"),
                        GameStatus.valueOf(row.getString("status")), row.getInt("remaining_time_blocks"), inventory, pickedUp,
                        events, summaries));
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new GamePersistenceException("Could not read the saved game", e);
        }
    }

    @Override
    public List<SavedGameSummary> list(String username) throws GamePersistenceException {
        try (var connection = connections.openConnection();
             var statement = connection.prepareStatement(OWNED_SAVES + RECENT_FIRST)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                List<SavedGameSummary> saves = new ArrayList<>();
                while (rows.next()) {
                    UUID runId = UUID.fromString(rows.getString("run_id"));
                    String name = rows.getString("save_name");
                    long timestamp = rows.getLong("saved_at");
                    Instant savedAt = rows.wasNull() ? null : Instant.ofEpochMilli(timestamp);
                    saves.add(new SavedGameSummary(runId, name.isBlank() ? SavedGameSummary.defaultName(runId) : name,
                            rows.getInt("day"), rows.getInt("energy"), rows.getInt("sanity"),
                            rows.getInt("academic_survival"), rows.getInt("money"), savedAt));
                }
                return saves;
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new GamePersistenceException("Could not list saved games", e);
        }
    }

    @Override
    public boolean delete(String username, UUID runId) throws GamePersistenceException {
        try (var connection = connections.openConnection();
             var statement = connection.prepareStatement("""
                     DELETE FROM game_saves WHERE run_id = ?
                     AND run_id IN (SELECT run_id FROM runs WHERE username = ?)
                     """)) {
            statement.setString(1, runId.toString());
            statement.setString(2, username);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new GamePersistenceException("Could not delete the saved game", e);
        }
    }

    @Override
    public List<RunSummary> listFinishedRuns(String username) throws GamePersistenceException {
        try (var connection = connections.openConnection();
             var statement = connection.prepareStatement("""
                     SELECT run_id, status, days_survived, final_energy, final_sanity,
                            final_academic_survival, final_money, grade_letter, finished_at
                     FROM runs WHERE username = ? AND status IN ('WON', 'LOST')
                     ORDER BY finished_at DESC, started_at DESC
                     """)) {
            statement.setString(1, username);
            try (var rows = statement.executeQuery()) {
                List<RunSummary> result = new ArrayList<>();
                while (rows.next()) result.add(readRunSummary(rows));
                return result;
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new GamePersistenceException("Could not list past runs", e);
        }
    }

    @Override
    public TranscriptData readTranscript(String username, UUID runId) throws GamePersistenceException {
        try (var connection = connections.openConnection()) {
            RunSummary summary;
            try (var statement = connection.prepareStatement("""
                    SELECT run_id, status, days_survived, final_energy, final_sanity,
                           final_academic_survival, final_money, grade_letter, finished_at
                    FROM runs WHERE username = ? AND run_id = ? AND status IN ('WON', 'LOST')
                    """)) {
                statement.setString(1, username);
                statement.setString(2, runId.toString());
                try (var rows = statement.executeQuery()) {
                    if (!rows.next()) return null;
                    summary = readRunSummary(rows);
                }
            }
            List<DaySummary> days = new ArrayList<>();
            try (var statement = connection.prepareStatement("SELECT * FROM day_summaries WHERE run_id = ? ORDER BY day")) {
                statement.setString(1, runId.toString());
                try (var rows = statement.executeQuery()) {
                    while (rows.next()) days.add(new DaySummary(rows.getInt("day"), rows.getString("weather"),
                            rows.getInt("energy"), rows.getInt("sanity"), rows.getInt("academic_survival"), rows.getInt("money")));
                }
            }
            List<EventRecord> events = new ArrayList<>();
            try (var statement = connection.prepareStatement("SELECT * FROM event_log WHERE run_id = ? ORDER BY id")) {
                statement.setString(1, runId.toString());
                try (var rows = statement.executeQuery()) {
                    while (rows.next()) events.add(new EventRecord(rows.getInt("day"), rows.getString("source"),
                            rows.getString("message"), new entity.StatEffects(rows.getInt("energy_delta"),
                            rows.getInt("sanity_delta"), rows.getInt("academic_delta"), rows.getInt("money_delta"))));
                }
            }
            return new TranscriptData(summary, days, events);
        } catch (SQLException | IllegalArgumentException e) {
            throw new GamePersistenceException("Could not read transcript", e);
        }
    }

    private RunSummary readRunSummary(ResultSet row) throws SQLException {
        long finishedAt = row.getLong("finished_at");
        boolean noFinishedAt = row.wasNull();
        return new RunSummary(UUID.fromString(row.getString("run_id")), row.getString("status"),
                row.getInt("days_survived"), row.getInt("final_energy"), row.getInt("final_sanity"),
                row.getInt("final_academic_survival"), row.getInt("final_money"), row.getString("grade_letter"),
                noFinishedAt ? null : Instant.ofEpochMilli(finishedAt));
    }
}
