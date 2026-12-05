package view;

import interface_adapter.hud.HudViewModel;
import interface_adapter.persistence.PersistenceController;
import interface_adapter.persistence.PersistenceViewModel;
import interface_adapter.quit_game.QuitGameController;
import interface_adapter.end_day.EndDayController;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.JOptionPane;

/**
 * The main in-game screen: the stats panel on top, the campus map in the
 * centre (Story 5), and the actions (Talk, Save, Load, End Day, Quit) at
 * the bottom.
 */
public class GameView extends JPanel {

    public static final String VIEW_NAME = "game";

    /** The Talk buttons for whoever is at the player's building (Story 7). */
    private TalkPanel talkPanel;
    private final JPanel footer = new JPanel(new BorderLayout());
    private final JPanel actionPanel = new JPanel(new FlowLayout());
    private final JButton quitButton = new JButton("Quit Game");
    private final JButton endDayButton = new JButton("End Day");
    private final JLabel placeholder = new JLabel("Your week at UofT begins.", SwingConstants.CENTER);

    public GameView(HudViewModel hudViewModel) {
        setLayout(new BorderLayout());
        add(new StatsPanel(hudViewModel), BorderLayout.NORTH);
        add(placeholder, BorderLayout.CENTER);

        footer.add(actionPanel, BorderLayout.NORTH);
        add(footer, BorderLayout.SOUTH);
    }

    public void addSaveGame(PersistenceController controller, PersistenceViewModel feedback) {
        JButton saveButton = new JButton("Save Game");
        JButton loadButton = new JButton("Load Game");
        JLabel message = new JLabel(" ", SwingConstants.CENTER);
        footer.add(message, BorderLayout.EAST);
        saveButton.addActionListener(e -> controller.save());
        loadButton.addActionListener(e -> controller.load());
        actionPanel.add(saveButton);
        actionPanel.add(loadButton);
        feedback.addPropertyChangeListener(event -> {
            var state = feedback.getState();
            if (talkPanel != null) {
                talkPanel.setButtonsEnabled(!state.busy());
            }
            saveButton.setEnabled(!state.busy());
            loadButton.setEnabled(!state.busy());
            quitButton.setEnabled(!state.busy());
            endDayButton.setEnabled(!state.busy());
            message.setText(state.message());
        });
    }

    /**
     * Puts the Talk buttons at the start of the action row (Story 7).
     * They only show up while the player is at a building with a
     * character in it.
     */
    public void addTalkPanel(TalkPanel talkPanel) {
        this.talkPanel = talkPanel;
        actionPanel.add(talkPanel, 0);
    }

    public void addInventory(InventoryPanel inventoryPanel) {
        footer.add(inventoryPanel, BorderLayout.CENTER);
    }

    public void addPickupPanel(PickupPanel pickupPanel) {
        footer.add(pickupPanel, BorderLayout.SOUTH);
    }

    public void addQuitGame(QuitGameController controller) {
        quitButton.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to quit? Unsaved progress will be lost.",
                    "Quit Game",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (choice == JOptionPane.YES_OPTION) {
                controller.execute();
            }
        });

        actionPanel.add(quitButton);
    }

    public void addEndDay(EndDayController controller){
        endDayButton.addActionListener(e -> controller.execute());
        actionPanel.add(endDayButton);
    }

    /** Puts the campus map in the centre of the screen (Story 5). */
    public void addMap(MapView mapView) {
        remove(placeholder);
        add(mapView, BorderLayout.CENTER);
    }

    public String getViewName() {
        return VIEW_NAME;
    }
}
