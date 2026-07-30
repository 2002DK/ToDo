import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class TodoApp extends JFrame {

    private static final Path DATA_FILE = Paths.get("tasks.json");

    private final DefaultListModel<Task> listModel = new DefaultListModel<>();
    private final JList<Task> taskList = new JList<>(listModel);
    private final JTextField inputField = new JTextField();

    public TodoApp() {
        super("To Do List");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(420, 520);
        setLocationRelativeTo(null);

        loadTasks();
        buildUi();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveTasks();
                dispose();
                System.exit(0);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        taskList.setCellRenderer(new TaskCellRenderer());
        taskList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int index = taskList.locationToIndex(e.getPoint());
                if (index < 0) {
                    return;
                }
                taskList.setSelectedIndex(index);
                Rectangle cellBounds = taskList.getCellBounds(index, index);
                if (cellBounds != null && e.getX() - cellBounds.x <= 24) {
                    toggleTask(index);
                }
            }
        });
        JScrollPane scrollPane = new JScrollPane(taskList);
        add(scrollPane, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputField.addActionListener(e -> addTask());
        inputPanel.add(inputField, BorderLayout.CENTER);
        JButton addButton = new JButton("Add");
        addButton.addActionListener(e -> addTask());
        inputPanel.add(addButton, BorderLayout.EAST);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 6, 0));
        JButton toggleButton = new JButton("Toggle Complete");
        toggleButton.addActionListener(e -> toggleTask(taskList.getSelectedIndex()));
        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.addActionListener(e -> deleteSelected());
        buttonPanel.add(toggleButton);
        buttonPanel.add(deleteButton);

        JPanel southPanel = new JPanel(new BorderLayout(6, 6));
        southPanel.add(inputPanel, BorderLayout.NORTH);
        southPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);

        InputMap im = taskList.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap am = taskList.getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteSelected");
        am.put("deleteSelected", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelected();
            }
        });
    }

    private void addTask() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        listModel.addElement(new Task(text, false));
        inputField.setText("");
        saveTasks();
    }

    private void toggleTask(int index) {
        if (index < 0 || index >= listModel.size()) {
            return;
        }
        listModel.get(index).toggleDone();
        taskList.repaint();
        saveTasks();
    }

    private void deleteSelected() {
        int index = taskList.getSelectedIndex();
        if (index < 0) {
            return;
        }
        listModel.remove(index);
        saveTasks();
    }

    private void loadTasks() {
        try {
            List<Task> tasks = TaskStorage.load(DATA_FILE);
            for (Task t : tasks) {
                listModel.addElement(t);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not load tasks: " + e.getMessage(),
                    "Load Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void saveTasks() {
        try {
            List<Task> tasks = java.util.Collections.list(listModel.elements());
            TaskStorage.save(tasks, DATA_FILE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not save tasks: " + e.getMessage(),
                    "Save Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static class TaskCellRenderer extends JCheckBox implements ListCellRenderer<Task> {
        TaskCellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Task> list, Task task,
                                                        int index, boolean isSelected, boolean cellHasFocus) {
            setText(task.getText());
            setSelected(task.isDone());
            setFont(list.getFont());
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            return this;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to default look and feel
            }
            new TodoApp().setVisible(true);
        });
    }
}
