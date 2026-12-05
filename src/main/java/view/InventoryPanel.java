package view;

import interface_adapter.item.InventoryViewModel;
import interface_adapter.item.ItemController;
import use_case.ItemDataAccessInterface;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Small ordered inventory display with a Use button for each item. */
public final class InventoryPanel extends JPanel implements PropertyChangeListener {
    private final InventoryViewModel viewModel;
    private final ItemDataAccessInterface items;
    private ItemController controller;
    public InventoryPanel(InventoryViewModel viewModel, ItemDataAccessInterface items) {
        this.viewModel = viewModel; this.items = items;
        setLayout(new FlowLayout(FlowLayout.LEFT));
        viewModel.addPropertyChangeListener(this); redraw();
    }
    public void setController(ItemController controller) { this.controller = controller; redraw(); }
    @Override public void propertyChange(PropertyChangeEvent event) { redraw(); }
    private void redraw() {
        removeAll(); add(new JLabel("Inventory (" + viewModel.getState().size() + "/5):"));
        for (String id : viewModel.getState()) {
            var item = items.getItem(id);
            String name = item == null ? id : item.getName();
            JButton button = new JButton("Use " + name);
            button.setEnabled(controller != null && item != null);
            button.setToolTipText(item != null && !item.hasEffect()
                    ? "This item will gain an effect in a later story."
                    : null);
            button.addActionListener(e -> {
                if (controller != null) controller.use(id);
            });
            add(button);
        }
        revalidate(); repaint();
    }
}
