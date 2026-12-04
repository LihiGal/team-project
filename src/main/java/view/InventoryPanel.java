package view;

import interface_adapter.item.InventoryState;
import interface_adapter.item.InventoryViewModel;
import interface_adapter.item.UseItemController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

public final class InventoryPanel extends JPanel implements PropertyChangeListener {
    private final InventoryViewModel model;
    private final JPanel rows = new JPanel(new GridLayout(0, 1));
    private UseItemController useController;
    public InventoryPanel(InventoryViewModel model) {
        this.model = model; setLayout(new GridLayout(0, 1)); setBorder(BorderFactory.createTitledBorder("Inventory (0/5)"));
        add(rows); model.addPropertyChangeListener(this); redraw(model.getState());
    }
    public void setUseItemController(UseItemController controller) { useController = controller; redraw(model.getState()); }
    @Override public void propertyChange(PropertyChangeEvent event) { redraw(model.getState()); }
    private void redraw(InventoryState state) {
        removeAll(); setBorder(BorderFactory.createTitledBorder("Inventory (" + state.itemIds().size() + "/5)"));
        rows.removeAll();
        for (String itemId : state.itemIds()) {
            JPanel row = new JPanel(); row.add(new JLabel(displayName(itemId)));
            JButton use = new JButton("Use"); use.setEnabled(useController != null);
            use.addActionListener(e -> useController.execute(itemId)); row.add(use); rows.add(row);
        }
        if (!state.message().isEmpty()) rows.add(new JLabel(state.message()));
        add(rows); revalidate(); repaint();
    }

    private static String displayName(String itemId) {
        String text = itemId.replace('_', ' ');
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
