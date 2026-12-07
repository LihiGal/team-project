package use_case.navigate;

import entity.GameState;
import entity.GameStatus;
import entity.Location;
import entity.Outcome;
import entity.Player;
import entity.StatEffects;
import use_case.AutoSave;
import use_case.GamePersistenceException;
import use_case.GameStateDataAccessInterface;
import use_case.LocationDataAccessInterface;

import java.util.ArrayList;
import java.util.List;

/**
 * Walking between campus buildings (Story 5).
 *
 * A walk costs {@link GameState#travelEnergyCost()} Energy (more in bad
 * weather) and is refused, at no cost, when the building is closed today
 * (by its open days or the weather) or they don't have enough Energy.
 * "Walking" to the building the player is already in costs nothing and
 * just opens its screen again. Walking with exactly enough Energy is allowed
 * and drops it to 0, which loses the game.
 */
public class NavigateInteractor implements NavigateInputBoundary {

    private final GameStateDataAccessInterface gameStateDataAccess;
    private final LocationDataAccessInterface locationDataAccess;
    private final NavigateOutputBoundary presenter;
    private final AutoSave autoSave;

    /** @param autoSave saves a game that a walk has just lost; may be null in tests */
    public NavigateInteractor(GameStateDataAccessInterface gameStateDataAccess,
                              LocationDataAccessInterface locationDataAccess,
                              NavigateOutputBoundary presenter, AutoSave autoSave) {
        this.gameStateDataAccess = gameStateDataAccess;
        this.locationDataAccess = locationDataAccess;
        this.presenter = presenter;
        this.autoSave = autoSave;
    }

    @Override
    public void execute(NavigateInputData inputData) {
        GameState game = gameStateDataAccess.getGameState();
        if (game == null) {
            presenter.prepareFailView("Start a new game first.");
            return;
        }
        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            presenter.prepareFailView("This game is over. Start a new game to keep playing.");
            return;
        }

        Location destination = locationDataAccess.getLocation(inputData.locationId());
        if (destination == null) {
            presenter.prepareFailView("There's no such place on campus.");
            return;
        }
        Player player = game.getPlayer();
        if (destination.getId().equals(game.getCurrentLocationId())) {
            // No walk is needed: open the building's screen again at no cost.
            presenter.prepareSuccessView(new NavigateOutputData(destination.getId(), destination.getName(),
                    destination.getDescription(), 0, player.getEnergy(), player.getSanity(),
                    player.getAcademicSurvival(), player.getMoney(), game.getStatus()));
            return;
        }
        String closedReason = game.closedReason(destination);
        if (closedReason != null) {
            presenter.prepareFailView(closedReason);
            return;
        }
        int cost = game.travelEnergyCost();
        if (player.getEnergy() < cost) {
            presenter.prepareFailView("You're too tired to walk to " + destination.getName()
                    + " (it takes " + cost + " Energy). End the day to rest.");
            return;
        }

        GameStatus status = game.apply(new Outcome.Builder()
                .effects(new StatEffects(-cost, 0, 0, 0))
                .moveTo(destination.getId())
                .message("You walk to " + destination.getName() + ".")
                .build());
        gameStateDataAccess.saveGameState(game);

        String autoSaveError = null;
        if (status != GameStatus.IN_PROGRESS && autoSave != null) {
            // Save the loss now, or loading the run would bring the game back.
            try {
                autoSave.save(game);
            } catch (GamePersistenceException e) {
                autoSaveError = AutoSave.FAILED_MESSAGE;
            }
        }

        presenter.prepareSuccessView(new NavigateOutputData(destination.getId(), destination.getName(),
                destination.getDescription(), cost, player.getEnergy(), player.getSanity(),
                player.getAcademicSurvival(), player.getMoney(), status));
        if (autoSaveError != null) {
            presenter.prepareFailView(autoSaveError);
        }
    }

    @Override
    public void showMap() {
        GameState game = gameStateDataAccess.getGameState();
        List<MapOutputData.Building> buildings = new ArrayList<MapOutputData.Building>();
        for (Location location : locationDataAccess.getAllLocations()) {
            String closedReason = game == null ? null : game.closedReason(location);
            buildings.add(new MapOutputData.Building(location.getId(), location.getName(), closedReason));
        }
        if (game == null) {
            presenter.prepareMapView(new MapOutputData(null, GameState.BASE_TRAVEL_ENERGY, buildings));
        } else {
            presenter.prepareMapView(new MapOutputData(game.getCurrentLocationId(),
                    game.travelEnergyCost(), buildings));
        }
    }
}
