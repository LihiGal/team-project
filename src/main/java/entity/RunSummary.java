package entity;

import java.time.Instant;
import java.util.UUID;

/** Metadata for a completed run in the past-runs list. */
public record RunSummary(UUID runId, String status, int daysSurvived, int energy, int sanity,
                         int academicSurvival, int money, String gradeLetter, Instant finishedAt) {
    public static String gradeFor(int academicSurvival) {
        if (academicSurvival >= 90) return "A";
        if (academicSurvival >= 80) return "B";
        if (academicSurvival >= 70) return "C";
        if (academicSurvival >= 60) return "D";
        return "F";
    }

    public static RunSummary from(GameState game) {
        return new RunSummary(game.getRunId(), game.getStatus().name(), game.getDay(),
                game.getPlayer().getEnergy(), game.getPlayer().getSanity(),
                game.getPlayer().getAcademicSurvival(), game.getPlayer().getMoney(),
                gradeFor(game.getPlayer().getAcademicSurvival()), Instant.now());
    }
}
