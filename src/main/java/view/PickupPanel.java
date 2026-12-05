package view;

import interface_adapter.item.ItemController;
import interface_adapter.item.PickupViewModel;
import use_case.ItemDataAccessInterface;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Location-specific pickup buttons shared by the map and location screens. */
public final class PickupPanel extends JPanel implements java.beans.PropertyChangeListener {
    private final ItemDataAccessInterface items;
    private ItemController controller;
    private final PickupViewModel viewModel;
    public PickupPanel(PickupViewModel viewModel, ItemDataAccessInterface items) {
        this.viewModel = viewModel; this.items = items;
        setLayout(new FlowLayout(FlowLayout.LEFT));
        viewModel.addPropertyChangeListener(this);
        redraw();
    }
    public void setController(ItemController controller) { this.controller = controller; redraw(); }
    @Override public void propertyChange(java.beans.PropertyChangeEvent event) { redraw(); }
    private void redraw() {
        removeAll();
        for (String id : viewModel.getState()) {
            var item = items.getItem(id);
            if (item == null) continue;
            JButton button = new JButton("Pick up " + item.getName());
            button.addActionListener(e -> controller.collect(id));
            button.setEnabled(controller != null);
            add(button);
        }
        revalidate(); repaint();
    }
}
