package view;

import interface_adapter.hud.HudViewModel;
import interface_adapter.navigate.LocationState;
import interface_adapter.navigate.LocationViewModel;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/**
 * The screen for the building the player just walked to: its name,
 * description, a Talk button for anyone who is there (Story 7) and a way
 * back to the map. Stories 6 and 12 add more that can be done here (pick
 * up an item, play a challenge).
 */
public class LocationView extends JPanel implements PropertyChangeListener {

    private final LocationViewModel locationViewModel;
    private final JLabel nameLabel = new JLabel();
    private final JTextArea descriptionArea = new JTextArea(4, 40);
    private final JLabel arrivalLabel = new JLabel(" ");
    private final JPanel actionPanel = new JPanel(new FlowLayout());
    private final JButton backButton = new JButton("Back to map");

    public LocationView(LocationViewModel locationViewModel, HudViewModel hudViewModel) {
        this.locationViewModel = locationViewModel;
        setLayout(new BorderLayout());
        add(new StatsPanel(hudViewModel), BorderLayout.NORTH);

        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 20f));
        descriptionArea.setEditable(false);
        descriptionArea.setFocusable(false);
        descriptionArea.setOpaque(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        arrivalLabel.setFont(arrivalLabel.getFont().deriveFont(Font.ITALIC));

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        body.add(nameLabel, BorderLayout.NORTH);
        body.add(descriptionArea, BorderLayout.CENTER);
        body.add(arrivalLabel, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        actionPanel.add(backButton);
        add(actionPanel, BorderLayout.SOUTH);

        locationViewModel.addPropertyChangeListener(this);
    }

    /** Puts the Talk buttons for whoever is here in front of "Back to map" (Story 7). */
    public void addTalkPanel(TalkPanel talkPanel) {
        actionPanel.add(talkPanel, 0);
    }

    public void addPickupPanel(PickupPanel pickupPanel) {
        actionPanel.add(pickupPanel, 0);
    }

    /** Given by AppBuilder: what "Back to map" does. */
    public void addBackAction(Runnable action) {
        backButton.addActionListener(e -> action.run());
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        LocationState state = locationViewModel.getState();
        nameLabel.setText(state.name());
        descriptionArea.setText(state.description());
        arrivalLabel.setText(state.arrivalMessage().isEmpty() ? " " : state.arrivalMessage());
    }

    public String getViewName() {
        return locationViewModel.getViewName();
    }
}
