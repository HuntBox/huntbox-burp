package io.huntbox;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class HuntBoxState {

    private static final HuntBoxState INSTANCE = new HuntBoxState();

    private String apiToken = "";
    private List<Box> boxes = new ArrayList<>();
    private Box selectedBox = null;

    @FunctionalInterface
    public interface StatusListener {
        void onStatus(String message, Color color);
    }

    private final List<StatusListener> statusListeners = new ArrayList<>();
    private final List<Runnable> boxListeners = new ArrayList<>();

    private HuntBoxState() {}

    public static HuntBoxState getInstance() {
        return INSTANCE;
    }

    public synchronized String getApiToken() { return apiToken; }

    public synchronized void setApiToken(String apiToken) {
        this.apiToken = apiToken != null ? apiToken : "";
    }

    public synchronized List<Box> getBoxes() { return new ArrayList<>(boxes); }

    public synchronized void setBoxes(List<Box> updatedBoxes) {
        this.boxes = new ArrayList<>();

        if (updatedBoxes != null) {
            for (Box box : updatedBoxes) {
                if (box != null) {
                    this.boxes.add(box);
                }
            }
        }
    }

    public synchronized Box getSelectedBox() { return selectedBox; }

    public synchronized void setSelectedBox(Box box) {
        this.selectedBox = box;
    }

    public synchronized void onHuntBoxTabStatusChange(StatusListener listener) {
        if (listener != null) {
            statusListeners.add(listener);
        }
    }

    public synchronized void notifyHuntBoxTabStatusChange(String message, Color color) {
        for (StatusListener listener : statusListeners) {
            listener.onStatus(message, color);
        }
    }

    public synchronized void onSelectedBoxChanged(Runnable listener) {
        if (listener != null && !boxListeners.contains(listener)) {
            boxListeners.add(listener);
        }
    }

    public void notifySelectedBoxChanged() {
        synchronized (boxListeners) {
            for (Runnable listener : boxListeners) {
                listener.run();
            }
        }
    }

}