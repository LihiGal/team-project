package entity;

/** The player's end-of-day snapshot shown in the transcript. */
public record DaySummary(int day, String weather, int energy, int sanity,
                         int academicSurvival, int money) {
    public DaySummary {
        weather = weather == null || weather.isBlank() ? "–" : weather;
    }
}
