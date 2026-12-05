package view;

import entity.DaySummary;
import entity.EventRecord;
import entity.RunSummary;
import interface_adapter.hud.HudViewModel;
import interface_adapter.transcript.TranscriptState;
import interface_adapter.transcript.TranscriptViewModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/** Displays the day summaries and event history for one run. */
public final class TranscriptView extends JPanel implements PropertyChangeListener {
    private final TranscriptViewModel viewModel;
    private final JLabel title = new JLabel("Transcript", SwingConstants.CENTER);
    private final JLabel grade = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel error = new JLabel(" ", SwingConstants.CENTER);
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"Day", "Weather", "Energy", "Sanity", "Academic", "Money", "What happened"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(rows);
    private final JButton back = new JButton("Back to menu");

    public TranscriptView(TranscriptViewModel viewModel, HudViewModel hudViewModel) {
        this.viewModel = viewModel;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        title.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new GridLayout(2, 1));
        footer.add(grade);
        footer.add(error);
        JPanel actions = new JPanel(new FlowLayout());
        actions.add(back);
        JPanel south = new JPanel(new BorderLayout());
        south.add(footer, BorderLayout.CENTER);
        south.add(actions, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        viewModel.addPropertyChangeListener(this);
        refresh(viewModel.getState());
    }

    public void addBackAction(Runnable action) { back.addActionListener(event -> action.run()); }

    public String getViewName() { return "transcript"; }

    @Override
    public void propertyChange(PropertyChangeEvent event) { refresh(viewModel.getState()); }

    private void refresh(TranscriptState state) {
        rows.setRowCount(0);
        RunSummary summary = state.summary();
        title.setText(summary == null ? "Transcript" : "Transcript — " + summary.status());
        grade.setText(summary == null ? " " : "Academic Survival: " + summary.academicSurvival()
                + "   Grade: " + summary.gradeLetter());
        error.setText(state.errorMessage().isEmpty() ? " " : state.errorMessage());
        error.setForeground(java.awt.Color.RED);

        for (DaySummary day : state.daySummaries()) {
            rows.addRow(new Object[]{day.day(), day.weather(), day.energy(), day.sanity(),
                    day.academicSurvival(), day.money(), eventsForDay(state.events(), day.day())});
        }
        if (state.daySummaries().isEmpty()) {
            for (EventRecord event : state.events()) {
                rows.addRow(new Object[]{event.day(), "–", "–", "–", "–", "–", event.message()});
            }
        }
    }

    private String eventsForDay(List<EventRecord> events, int day) {
        List<String> messages = new ArrayList<>();
        for (EventRecord event : events) {
            if (event.day() == day && !event.message().isBlank()) messages.add(event.message());
        }
        return String.join(" | ", messages);
    }
}
