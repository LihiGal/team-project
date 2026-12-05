package interface_adapter.talk_to_npc;

import org.junit.jupiter.api.Test;
import use_case.talk_to_npc.ChooseOptionOutputData;
import use_case.talk_to_npc.NpcsHereOutputData;
import use_case.talk_to_npc.StartTalkOutputData;
import use_case.talk_to_npc.TalkToNpcOutputBoundary;
import entity.GameStatus;

import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingThreadTalkToNpcPresenterTest {

    /**
     * Fake presenter: writes down the name of each method that was
     * called, and whether it was called on Swing's thread.
     */
    private static class RecordingPresenter implements TalkToNpcOutputBoundary {
        private final List<String> calls = new ArrayList<String>();
        private final List<Boolean> wasOnSwingThread = new ArrayList<Boolean>();
        private Object lastData;

        private void record(String call, Object data) {
            calls.add(call);
            wasOnSwingThread.add(SwingUtilities.isEventDispatchThread());
            lastData = data;
        }

        @Override
        public void prepareNpcsHereView(NpcsHereOutputData outputData) {
            record("npcsHere", outputData);
        }

        @Override
        public void prepareDialogueView(StartTalkOutputData outputData) {
            record("dialogue", outputData);
        }

        @Override
        public void prepareResultView(ChooseOptionOutputData outputData) {
            record("result", outputData);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            record("fail", errorMessage);
        }

        @Override
        public void prepareGameView() {
            record("game", null);
        }
    }

    /** Waits until Swing has finished everything that was handed to it so far. */
    private void waitForSwing() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                // Nothing to do. Getting here means the queue before us is empty.
            }
        });
    }

    private ChooseOptionOutputData makeResultData() {
        return new ChooseOptionOutputData("She glares.", 100, 90, 50, 50, 1, 2,
                "residence", GameStatus.IN_PROGRESS, false);
    }

    @Test
    void callsFromABackgroundThreadAreMovedToSwingsThread() throws Exception {
        RecordingPresenter real = new RecordingPresenter();
        SwingThreadTalkToNpcPresenter presenter = new SwingThreadTalkToNpcPresenter(real);

        // The test itself is not running on Swing's thread.
        presenter.prepareResultView(makeResultData());
        waitForSwing();

        assertEquals(1, real.calls.size());
        assertEquals("result", real.calls.get(0));
        assertTrue(real.wasOnSwingThread.get(0));
    }

    @Test
    void everyMethodIsPassedOnInTheOrderItWasCalled() throws Exception {
        RecordingPresenter real = new RecordingPresenter();
        SwingThreadTalkToNpcPresenter presenter = new SwingThreadTalkToNpcPresenter(real);

        presenter.prepareNpcsHereView(new NpcsHereOutputData(new ArrayList<String>(), new ArrayList<String>()));
        presenter.prepareDialogueView(new StartTalkOutputData("vendor", "Vendor", "greeting", "Hi.",
                new ArrayList<String>(), new ArrayList<String>()));
        presenter.prepareResultView(makeResultData());
        presenter.prepareFailView("Autosave failed. Please save manually.");
        presenter.prepareGameView();
        waitForSwing();

        assertEquals(5, real.calls.size());
        assertEquals("npcsHere", real.calls.get(0));
        assertEquals("dialogue", real.calls.get(1));
        assertEquals("result", real.calls.get(2));
        assertEquals("fail", real.calls.get(3));
        assertEquals("game", real.calls.get(4));
        for (int i = 0; i < real.wasOnSwingThread.size(); i++) {
            assertTrue(real.wasOnSwingThread.get(i));
        }
    }

    @Test
    void theDataIsPassedOnUnchanged() throws Exception {
        RecordingPresenter real = new RecordingPresenter();
        SwingThreadTalkToNpcPresenter presenter = new SwingThreadTalkToNpcPresenter(real);
        ChooseOptionOutputData data = makeResultData();

        presenter.prepareResultView(data);
        waitForSwing();

        assertSame(data, real.lastData);
    }

    @Test
    void callsMadeOnSwingsThreadHappenStraightAway() throws Exception {
        final RecordingPresenter real = new RecordingPresenter();
        final SwingThreadTalkToNpcPresenter presenter = new SwingThreadTalkToNpcPresenter(real);
        final List<Integer> callsSeenRightAfter = new ArrayList<Integer>();

        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                presenter.prepareGameView();
                // No waiting: the real presenter must already have been called.
                callsSeenRightAfter.add(real.calls.size());
            }
        });

        assertEquals(1, callsSeenRightAfter.get(0).intValue());
        assertTrue(real.wasOnSwingThread.get(0));
    }
}
