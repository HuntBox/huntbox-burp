package io.huntbox;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

public class SearchDialog extends JDialog {

    private final List<Box> boxes;
    private final HuntBoxState state = HuntBoxState.getInstance();

    private final JTextField searchField = new JTextField();
    private final DefaultListModel<Box> listModel = new DefaultListModel<>();
    private final JList<Box> boxList = new JList<>(listModel);

    private Box selectedBox;

    public SearchDialog(Window owner) {
        super(
            owner,
            "Save to another box",
            ModalityType.APPLICATION_MODAL
        );

        this.boxes = List.copyOf(state.getBoxes());

        setSize(450, 400);
        setLocationRelativeTo(owner);

        boxList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        boxList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
            ) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                return label;
            }
        });

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchPanel.add(new JLabel("Search box:"), BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        content.add(searchPanel, BorderLayout.NORTH);

        content.add(new JScrollPane(boxList), BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel");
        JButton selectButton = new JButton("Select");

        selectButton.setBackground(new Color(0, 122, 204));
        selectButton.setForeground(Color.WHITE);
        selectButton.setOpaque(true);
        selectButton.setBorderPainted(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(selectButton);

        content.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(selectButton);

        setContentPane(content);

        populateBoxesList(this.boxes);

        cancelButton.addActionListener(e -> dispose());
        selectButton.addActionListener(e -> selectBoxAndClose());

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterBoxes(); }
            @Override public void removeUpdate(DocumentEvent e) { filterBoxes(); }
            @Override public void changedUpdate(DocumentEvent e) { filterBoxes(); }
        });

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (listModel.isEmpty()) {
                    return;
                }

                if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    boxList.requestFocusInWindow();
                    if (boxList.getSelectedIndex() == -1) {
                        boxList.setSelectedIndex(0);
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                    boxList.requestFocusInWindow();
                    if (boxList.getSelectedIndex() == -1) {
                        boxList.setSelectedIndex(listModel.getSize() - 1);
                    }
                }
            }
        });

        boxList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    selectBoxAndClose();
                }
            }
        });

        boxList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int index = boxList.locationToIndex(e.getPoint());
                    if (index != -1 && boxList.getCellBounds(index, index).contains(e.getPoint())) {
                        selectBoxAndClose();
                    }
                }
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                searchField.requestFocusInWindow();
            }
        });
    }

    private void filterBoxes() {
        String query = searchField.getText().trim().toLowerCase();

        List<Box> filtered = boxes.stream()
            .filter(box -> {
                String name = box.name() != null ? box.name() : "";
                return name.toLowerCase().contains(query);
            })
            .toList();

        populateBoxesList(filtered);
    }

    private void populateBoxesList(List<Box> source) {
        listModel.clear();

        int indexToSelect = 0;
        Box previouslySelected = state.getSelectedBox();

        for (int i = 0; i < source.size(); i++) {
            Box current = source.get(i);
            listModel.addElement(current);

            if (
                previouslySelected != null
                && current.uuid() != null
                && current.uuid().equals(previouslySelected.uuid())
            ) {
                indexToSelect = i;
            }
        }

        if (!listModel.isEmpty()) {
            boxList.setSelectedIndex(indexToSelect);
            boxList.ensureIndexIsVisible(indexToSelect);
        }
    }

    private void selectBoxAndClose() {
        selectedBox = boxList.getSelectedValue();

        if (selectedBox != null) {
            dispose();
        }
    }

    public Box getSelectedBox() {
        return selectedBox;
    }

}