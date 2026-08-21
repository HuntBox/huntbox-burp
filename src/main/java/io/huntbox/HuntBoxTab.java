package io.huntbox;

import burp.api.montoya.MontoyaApi;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class HuntBoxTab extends JPanel {

    private final MontoyaApi api;
    private final HuntBoxClient client;
    private final HuntBoxState state = HuntBoxState.getInstance();

    private final JPasswordField apiTokenField;
    private final JLabel statusLabel;
    private final JComboBox<Box> boxSelector;
    private final JButton loadButton;

    private boolean isUpdatingSelection = false;

    public HuntBoxTab(MontoyaApi api, HuntBoxClient client) {
        this.api = api;
        this.client = client;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();

        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        // API Token
        c.gridx = 0;
        c.gridy = 0;
        panel.add(new JLabel("API Token"), c);

        apiTokenField = new JPasswordField(35);
        apiTokenField.setText(state.getApiToken());

        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(apiTokenField, c);

        // STATUS
        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Status"), c);

        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(Color.GRAY);

        c.gridx = 1;
        panel.add(statusLabel, c);

        // CURRENT BOX
        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Current Box"), c);

        boxSelector = new JComboBox<>();

        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(boxSelector, c);

        // LOAD / REFRESH BUTTON
        c.gridx = 1;
        c.gridy = 3;
        c.fill = GridBagConstraints.NONE;

        loadButton = new JButton("Load Boxes");
        panel.add(loadButton, c);

        add(panel, BorderLayout.NORTH);

        populateBoxesDropdown();

        apiTokenField.getDocument().addDocumentListener(new DocumentListener() {
            private void updateApiTokenState() {
                String token = new String(apiTokenField.getPassword()).trim();
                state.setApiToken(token);
            }

            @Override public void insertUpdate(DocumentEvent e) { updateApiTokenState(); }
            @Override public void removeUpdate(DocumentEvent e) { updateApiTokenState(); }
            @Override public void changedUpdate(DocumentEvent e) { updateApiTokenState(); }
        });

        state.onHuntBoxTabStatusChange((message, color) ->
            SwingUtilities.invokeLater(() -> setStatus(message, color))
        );

        boxSelector.addActionListener(e -> {
            if (isUpdatingSelection) {
                return;
            }
            Box selected = (Box) boxSelector.getSelectedItem();
            if (selected != null) {
                state.setSelectedBox(selected);
            }
        });

        state.onSelectedBoxChanged(() ->
            SwingUtilities.invokeLater(() -> populateBoxesDropdown())
        );

        loadButton.addActionListener(e -> fetchBoxes());
    }

    public void fetchBoxes() {
        String apiToken = state.getApiToken();

        if (apiToken.isEmpty()) {
            setStatus("API token is empty", Color.RED);
            return;
        }

        loadButton.setEnabled(false);
        setStatus("Loading boxes...", Color.GRAY);

        new SwingWorker<Boolean, Void>() {

            @Override
            protected Boolean doInBackground() {
                return client.fetchBoxes();
            }

            @Override
            protected void done() {
                loadButton.setEnabled(true);

                try {
                    boolean success = get();

                    if (success) {
                        populateBoxesDropdown();

                        int boxesCount = state.getBoxes().size();

                        if (boxesCount == 0) {
                            setStatus("No boxes found", Color.GRAY);
                            loadButton.setText("Load Boxes");
                        } else {
                            setStatus(
                                String.format(
                                    "Loaded successfully (%d %s)",
                                    boxesCount,
                                    boxesCount == 1 ? "box" : "boxes"
                                ),
                                new Color(0, 130, 0)
                            );
                            loadButton.setText("Refresh Boxes");
                        }
                    } else {
                        loadButton.setText("Load Boxes");
                    }
                } catch (Exception e) {
                    HuntBoxLogger.error(api, "An error occurred while loading boxes: " + e.getMessage());
                    setStatus("Unexpected error. Check error log", Color.RED);
                }
            }

        }.execute();
    }

    private void populateBoxesDropdown() {
        List<Box> boxes = state.getBoxes();

        if (boxes == null || boxes.isEmpty()) {
            boxSelector.removeAllItems();
            return;
        }

        Box previouslySelected = state.getSelectedBox();

        isUpdatingSelection = true;
        try {
            boxSelector.removeAllItems();

            for (Box box : boxes) {
                boxSelector.addItem(box);
            }

            if (previouslySelected != null && previouslySelected.uuid() != null) {
                for (int i = 0; i < boxSelector.getItemCount(); i++) {
                    Box current = boxSelector.getItemAt(i);
                    if (current.uuid().equals(previouslySelected.uuid())) {
                        boxSelector.setSelectedIndex(i);
                        state.setSelectedBox(current);
                        return;
                    }
                }
            }

            // Fallback
            state.setSelectedBox(boxes.get(0));
            boxSelector.setSelectedIndex(0);
        } finally {
            isUpdatingSelection = false;
        }
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

}