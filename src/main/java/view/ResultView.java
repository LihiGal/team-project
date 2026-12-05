package view;

import interface_adapter.result.ResultState;
import interface_adapter.result.ResultViewModel;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

public class ResultView extends JPanel implements PropertyChangeListener {

    public static final String VIEW_NAME = "result";

    private final JLabel titleLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel messageLabel = new JLabel("", SwingConstants.CENTER);
    /** The NPC's last reply, if the game ended in a conversation. A text area, not an
     *  HTML label, so the text is never read as markup (it will come from an LLM in S11). */
    private final JTextArea lastEventArea = new JTextArea(3, 36);
    private final JButton backButton = new JButton("Back to Main Menu");
    private final JButton transcriptButton = new JButton("View Transcript");

    public ResultView(ResultViewModel resultViewModel){
        setLayout(new BorderLayout());

        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 32));
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));

        lastEventArea.setFont(new Font("SansSerif", Font.ITALIC, 14));
        lastEventArea.setEditable(false);
        lastEventArea.setFocusable(false);
        lastEventArea.setOpaque(false);
        lastEventArea.setLineWrap(true);
        lastEventArea.setWrapStyleWord(true);
        lastEventArea.setVisible(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        messageLabel.setAlignmentX(CENTER_ALIGNMENT);
        lastEventArea.setAlignmentX(CENTER_ALIGNMENT);
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(20));
        content.add(lastEventArea);
        content.add(messageLabel);
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.add(content);
        add(centerPanel, BorderLayout.CENTER);
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(transcriptButton);
        buttonPanel.add(backButton);
        add(buttonPanel, BorderLayout.SOUTH);
        resultViewModel.addPropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt){
        ResultState state = (ResultState) evt.getNewValue();

        if (state.isWon()){
            titleLabel.setText("YOU WIN!");
            titleLabel.setForeground(new Color(0, 128, 0));
        }else{
            titleLabel.setText("GAME OVER");
            titleLabel.setForeground(Color.RED);
        }

        messageLabel.setText(state.getMessage());
        lastEventArea.setText(state.getLastEvent());
        lastEventArea.setVisible(!state.getLastEvent().isEmpty());
    }

    public void addBackAction(Runnable action){
        backButton.addActionListener(e -> action.run());
    }

    public void addTranscriptAction(Runnable action) {
        transcriptButton.addActionListener(e -> action.run());
    }

    public String getViewName(){
        return VIEW_NAME;
    }
}
