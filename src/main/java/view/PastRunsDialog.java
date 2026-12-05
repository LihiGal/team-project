package view;

import entity.RunSummary;
import interface_adapter.transcript.PastRunsViewModel;
import interface_adapter.transcript.ViewTranscriptController;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

/** Selects an archived run and opens its transcript. */
public final class PastRunsDialog {
    private final Component owner;
    private final ViewTranscriptController controller;
    private final PastRunsViewModel viewModel;
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"Result", "Days", "Academic", "Grade"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(rows);
    private final JButton view = new JButton("View transcript");
    private JDialog dialog;
    private List<RunSummary> runs = List.of();

    public PastRunsDialog(Component owner, ViewTranscriptController controller,
                          PastRunsViewModel viewModel) {
        this.owner = owner;
        this.controller = controller;
        this.viewModel = viewModel;
        viewModel.addPropertyChangeListener(event -> refresh());
        table.getSelectionModel().addListSelectionListener(event -> refreshControls());
        view.addActionListener(event -> {
            RunSummary selected = selected();
            if (selected != null) {
                close();
                controller.view(selected.runId());
            }
        });
    }

    public void open() {
        if (dialog == null) {
            dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(owner),
                    "Past Runs", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            JPanel content = new JPanel(new BorderLayout(8, 8));
            content.add(new JScrollPane(table), BorderLayout.CENTER);
            JPanel buttons = new JPanel(new FlowLayout());
            buttons.add(view);
            JButton close = new JButton("Close");
            close.addActionListener(event -> close());
            buttons.add(close);
            content.add(buttons, BorderLayout.SOUTH);
            dialog.setContentPane(content);
            dialog.setSize(520, 300);
            dialog.setLocationRelativeTo(owner);
        }
        controller.listPastRuns();
        refresh();
        dialog.setVisible(true);
    }

    private void refresh() {
        rows.setRowCount(0);
        runs = viewModel.getState();
        for (RunSummary run : runs) {
            rows.addRow(new Object[]{run.status(), run.daysSurvived(), run.academicSurvival(), run.gradeLetter()});
        }
        refreshControls();
    }

    private void refreshControls() {
        view.setEnabled(selected() != null);
    }

    private RunSummary selected() {
        int index = table.getSelectedRow();
        return index >= 0 && index < runs.size() ? runs.get(index) : null;
    }

    private void close() {
        if (dialog != null) {
            dialog.dispose();
            dialog = null;
        }
    }
}
