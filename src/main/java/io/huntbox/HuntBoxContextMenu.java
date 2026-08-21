package io.huntbox;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.contextmenu.MessageEditorHttpRequestResponse;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class HuntBoxContextMenu implements ContextMenuItemsProvider {

    private final HuntBoxClient client;
    private final HuntBoxState state = HuntBoxState.getInstance();

    public HuntBoxContextMenu(HuntBoxClient client) {
        this.client = client;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        HttpRequestResponse message = getRequestResponse(event);

        if (message == null) {
            return Collections.emptyList();
        }

        JMenu menu = new JMenu("HuntBox");
        Box selectedBox = state.getSelectedBox();

        if (selectedBox != null) {
            String boxName = selectedBox.name();
            menu.add(createSaveMenuItem("Save Request to \"" + boxName + "\"", message, selectedBox, HuntBoxClient.REQUEST_TYPE));
            menu.add(createSaveMenuItem("Save Endpoint to \"" + boxName + "\"", message, selectedBox, HuntBoxClient.ENDPOINT_TYPE));
            menu.addSeparator();
        }

        menu.add(createSaveMenuItem("Save Request to...", message, null, HuntBoxClient.REQUEST_TYPE));
        menu.add(createSaveMenuItem("Save Endpoint to...", message, null, HuntBoxClient.ENDPOINT_TYPE));

        return Collections.singletonList(menu);
    }

    private HttpRequestResponse getRequestResponse(ContextMenuEvent event) {
        Optional<MessageEditorHttpRequestResponse> editor = event.messageEditorRequestResponse();

        if (editor.isPresent()) {
            return editor.get().requestResponse();
        }

        List<HttpRequestResponse> selected = event.selectedRequestResponses();
        if (selected != null && selected.size() == 1) {
            return selected.get(0);
        }

        return null;
    }

    private JMenuItem createSaveMenuItem(String text, HttpRequestResponse message, Box selectedBox, String saveType) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> {
            if (selectedBox == null) {
                chooseAndSaveSelected(message, saveType);
            } else {
                saveSelected(message, selectedBox, saveType);
            }
        });
        return item;
    }

    private void chooseAndSaveSelected(HttpRequestResponse message, String saveType) {
        List<Box> boxes = state.getBoxes();

        if (boxes.isEmpty()) {
            HuntBoxNotifier.showWarning(
                "HuntBox",
                "No boxes found. Please load your boxes from the HuntBox tab."
            );
            return;
        }

        SearchDialog dialog = new SearchDialog(null);
        dialog.setVisible(true);

        Box selectedBox = dialog.getSelectedBox();

        if (selectedBox != null) {
            state.setSelectedBox(selectedBox);
            state.notifySelectedBoxChanged();
            saveSelected(message, selectedBox, saveType);
        }
    }

    private void saveSelected(HttpRequestResponse message, Box selectedBox, String saveType) {
        String apiToken = state.getApiToken();

        if (apiToken == null || apiToken.isBlank()) {
            HuntBoxNotifier.showWarning(
                "HuntBox",
                "HuntBox API token is empty. Please enter your API token in the HuntBox tab."
            );
            return;
        }

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return client.saveToHuntBox(message, selectedBox, saveType);
            }
        }.execute();
    }

}