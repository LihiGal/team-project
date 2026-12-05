package interface_adapter.talk_to_npc;

import use_case.talk_to_npc.ChooseOptionOutputData;
import use_case.talk_to_npc.NpcsHereOutputData;
import use_case.talk_to_npc.StartTalkOutputData;
import use_case.talk_to_npc.TalkToNpcOutputBoundary;

import javax.swing.SwingUtilities;

/**
 * Makes sure the talk presenter always runs on Swing's own thread.
 *
 * Since Story 11, picking a response can take a few seconds because the
 * LLM is writing the reply. To keep the window from freezing, the view
 * runs that part on a background thread. But Swing has a rule: only its
 * own thread (the Event Dispatch Thread) may touch what is on screen,
 * and the presenter's updates end up changing labels and buttons.
 *
 * So this class sits in front of the real presenter. Every call is
 * passed straight on if we are already on Swing's thread, and handed
 * over to Swing's thread if we are not. The real presenter does not
 * change at all, and its tests stay simple.
 */
public class SwingThreadTalkToNpcPresenter implements TalkToNpcOutputBoundary {

    private final TalkToNpcOutputBoundary presenter;

    /** @param presenter the real presenter that every call is passed on to */
    public SwingThreadTalkToNpcPresenter(TalkToNpcOutputBoundary presenter) {
        this.presenter = presenter;
    }

    @Override
    public void prepareNpcsHereView(final NpcsHereOutputData outputData) {
        runOnSwingThread(new Runnable() {
            @Override
            public void run() {
                presenter.prepareNpcsHereView(outputData);
            }
        });
    }

    @Override
    public void prepareDialogueView(final StartTalkOutputData outputData) {
        runOnSwingThread(new Runnable() {
            @Override
            public void run() {
                presenter.prepareDialogueView(outputData);
            }
        });
    }

    @Override
    public void prepareResultView(final ChooseOptionOutputData outputData) {
        runOnSwingThread(new Runnable() {
            @Override
            public void run() {
                presenter.prepareResultView(outputData);
            }
        });
    }

    @Override
    public void prepareFailView(final String errorMessage) {
        runOnSwingThread(new Runnable() {
            @Override
            public void run() {
                presenter.prepareFailView(errorMessage);
            }
        });
    }

    @Override
    public void prepareGameView() {
        runOnSwingThread(new Runnable() {
            @Override
            public void run() {
                presenter.prepareGameView();
            }
        });
    }

    private void runOnSwingThread(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        } else {
            // invokeLater puts the update in Swing's queue. Updates come
            // out of the queue in the order they went in.
            SwingUtilities.invokeLater(update);
        }
    }
}
