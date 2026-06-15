import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.*;

class DigitalFileSystem {

    static abstract class StorageItem {
        String name;
        int size;

        StorageItem(String name, int size) {
            this.name = name;
            this.size = size;
        }

        abstract String displayString();
    }

    static class MyFile extends StorageItem {
        int id;
        String type;
        ArrayList<Integer> blocks;

        MyFile(int id, String name, String type, int size) {
            super(name, size);
            this.id = id;
            this.type = type;
            blocks = new ArrayList<>();
        }

        public String displayString() {
            return name + " | " + type + " | " + size + "MB | Blocks: " + blocks;
        }
    }

    static class Folder extends StorageItem {
        LinkedList<MyFile> files;
        ArrayList<Folder> folders;

        Folder(String name) {
            super(name, 0);
            files = new LinkedList<>();
            folders = new ArrayList<>();
        }

        void addFile(MyFile file) {
            files.add(file);
        }

        void removeFile(String name) {
            files.removeIf(f -> f.name.equalsIgnoreCase(name));
        }

        public String displayString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Folder: ").append(name).append("\n");
            for (Folder f : folders) {
                sb.append("  [SubFolder] -> ").append(f.name).append("\n");
            }
            for (MyFile f : files) {
                sb.append("  [File] -> ").append(f.displayString()).append("\n");
            }
            return sb.toString();
        }
    }

    static class AllocationManager {
        PriorityQueue<Integer> freeBlocks;

        AllocationManager() {
            freeBlocks = new PriorityQueue<>();
            for (int i = 1; i <= 50; i++)
                freeBlocks.add(i);
        }

        ArrayList<Integer> allocate(int size) {
            ArrayList<Integer> allocated = new ArrayList<>();
            for (int i = 0; i < size && !freeBlocks.isEmpty(); i++)
                allocated.add(freeBlocks.poll());
            return allocated;
        }

        void release(ArrayList<Integer> blocks) {
            freeBlocks.addAll(blocks);
        }

        int getFreeSize() {
            return freeBlocks.size();
        }
    }

    static class HistoryNode {
        String operation;
        HistoryNode prev;
        HistoryNode next;

        HistoryNode(String op) {
            operation = op;
        }
    }

    static class History {
        HistoryNode head;
        HistoryNode tail;

        void add(String op) {
            HistoryNode node = new HistoryNode(op);
            if (head == null) {
                head = tail = node;
            } else {
                tail.next = node;
                node.prev = tail;
                tail = node;
            }
        }

        String getHistoryString() {
            StringBuilder sb = new StringBuilder();
            HistoryNode temp = head;
            while (temp != null) {
                sb.append(temp.operation).append("\n");
                temp = temp.next;
            }
            return sb.toString();
        }
    }

    static class FileSystem {
        Folder root = new Folder("Root");
        AllocationManager allocator = new AllocationManager();
        Stack<MyFile> deleted = new Stack<>();
        Queue<String> requests = new LinkedList<>();
        History history = new History();
        int fileID = 1;

        String createFile(String folder, String fileName, String type, int size) {
            Folder f = getFolder(folder);
            if (f == null) {
                return "Folder Not Found!";
            }
            MyFile file = new MyFile(fileID++, fileName, type, size);
            file.blocks = allocator.allocate(size);
            f.addFile(file);
            requests.add("CREATE");
            history.add("Created file: " + fileName + " in " + folder);
            return "File Created Successfully!\nBlocks Allocated: " + file.blocks;
        }

        String deleteFile(String folder, String fileName) {
            Folder f = getFolder(folder);
            if (f == null) return "Folder Not Found!";

            for (MyFile file : f.files) {
                if (file.name.equalsIgnoreCase(fileName)) {
                    deleted.push(file);
                    allocator.release(file.blocks);
                    f.removeFile(fileName);
                    requests.add("DELETE");
                    history.add("Deleted file: " + fileName + " from " + folder);
                    return "File '" + fileName + "' deleted successfully.";
                }
            }
            return "File Not Found!";
        }

        String restore() {
            if (deleted.empty()) {
                return "Nothing To Restore!";
            }
            MyFile file = deleted.pop();
            file.blocks = allocator.allocate(file.size);
            root.addFile(file);
            history.add("Restored file: " + file.name + " to Root");
            return "Restored file '" + file.name + "' to Root folder.";
        }

        String search(String name) {
            for (MyFile f : root.files) {
                if (f.name.equalsIgnoreCase(name)) {
                    return "Found in Root: " + f.displayString();
                }
            }
            for (Folder sub : root.folders) {
                for (MyFile f : sub.files) {
                    if (f.name.equalsIgnoreCase(name)) {
                        return "Found in Folder [" + sub.name + "]: " + f.displayString();
                    }
                }
            }
            return "File Not Found!";
        }

        Folder getFolder(String name) {
            if (root.name.equalsIgnoreCase(name)) return root;
            for (Folder f : root.folders) {
                if (f.name.equalsIgnoreCase(name)) return f;
            }
            return null;
        }

        String createFolder(String name) {
            root.folders.add(new Folder(name));
            history.add("Folder Created: " + name);
            return "Folder '" + name + "' created successfully.";
        }

        String viewStorage() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== STORAGE TREE ===\n");
            sb.append(root.displayString());
            for (Folder f : root.folders) {
                sb.append(f.displayString());
            }
            sb.append("\nAvailable Free Blocks: ").append(allocator.getFreeSize());
            return sb.toString();
        }

        String showHistory() {
            String hist = history.getHistoryString();
            return hist.isEmpty() ? "No history records found." : "=== OPERATION HISTORY ===\n" + hist;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FileSystem fs = new FileSystem();

            JFrame frame = new JFrame("Digital File System Dashboard");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(850, 550);
            frame.setLayout(new BorderLayout(10, 10));

            JPanel controlPanel = new JPanel();
            controlPanel.setLayout(new GridLayout(7, 1, 5, 5));
            controlPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JButton btnCreateFolder = new JButton("1. Create Folder");
            JButton btnCreateFile   = new JButton("2. Create File");
            JButton btnDeleteFile   = new JButton("3. Delete File");
            JButton btnSearchFile   = new JButton("4. Search File");
            JButton btnRestoreFile  = new JButton("5. Restore File");
            JButton btnViewStorage  = new JButton("6. View Storage");
            JButton btnHistory      = new JButton("7. View History");

            controlPanel.add(btnCreateFolder);
            controlPanel.add(btnCreateFile);
            controlPanel.add(btnDeleteFile);
            controlPanel.add(btnSearchFile);
            controlPanel.add(btnRestoreFile);
            controlPanel.add(btnViewStorage);
            controlPanel.add(btnHistory);

            frame.add(controlPanel, BorderLayout.WEST);

            JPanel displayPanel = new JPanel(new BorderLayout());
            displayPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));

            JTextArea outputConsole = new JTextArea();
            outputConsole.setEditable(false);
            outputConsole.setFont(new Font("Monospaced", Font.PLAIN, 13));
            outputConsole.setText("Welcome to the Digital File System!\nSelect an operation from the left control panel.\n");

            JScrollPane scrollPane = new JScrollPane(outputConsole);
            displayPanel.add(new JLabel("Console Output:"), BorderLayout.NORTH);
            displayPanel.add(scrollPane, BorderLayout.CENTER);

            frame.add(displayPanel, BorderLayout.CENTER);

            btnCreateFolder.addActionListener(e -> {
                String folderName = JOptionPane.showInputDialog(frame, "Enter New Folder Name:", "Create Folder", JOptionPane.QUESTION_MESSAGE);
                if (folderName != null && !folderName.trim().isEmpty()) {
                    String status = fs.createFolder(folderName.trim());
                    outputConsole.setText(status);
                }
            });

            btnCreateFile.addActionListener(e -> {
                JTextField folderField = new JTextField("Root");
                JTextField nameField = new JTextField();
                JTextField typeField = new JTextField(".txt");
                JTextField sizeField = new JTextField();

                Object[] inputFields = {
                        "Target Folder Name:", folderField,
                        "File Name:", nameField,
                        "File Type/Extension:", typeField,
                        "Size (Blocks):", sizeField
                };

                int option = JOptionPane.showConfirmDialog(frame, inputFields, "Create New File", JOptionPane.OK_CANCEL_OPTION);
                if (option == JOptionPane.OK_OPTION) {
                    try {
                        String folder = folderField.getText().trim();
                        String name = nameField.getText().trim();
                        String type = typeField.getText().trim();
                        int size = Integer.parseInt(sizeField.getText().trim());

                        if (name.isEmpty() || type.isEmpty()) {
                            outputConsole.setText("Error: File name and type cannot be empty.");
                            return;
                        }

                        String status = fs.createFile(folder, name, type, size);
                        outputConsole.setText(status);
                    } catch (NumberFormatException ex) {
                        outputConsole.setText("Error: Size must be a valid integer numerical value.");
                    }
                }
            });

            btnDeleteFile.addActionListener(e -> {
                JTextField folderField = new JTextField("Root");
                JTextField nameField = new JTextField();

                Object[] inputFields = {
                        "Folder Name:", folderField,
                        "File Name to Delete:", nameField
                };

                int option = JOptionPane.showConfirmDialog(frame, inputFields, "Delete File", JOptionPane.OK_CANCEL_OPTION);
                if (option == JOptionPane.OK_OPTION) {
                    String folder = folderField.getText().trim();
                    String name = nameField.getText().trim();
                    String status = fs.deleteFile(folder, name);
                    outputConsole.setText(status);
                }
            });

            btnSearchFile.addActionListener(e -> {
                String fileName = JOptionPane.showInputDialog(frame, "Enter File Name to Search:", "Search File", JOptionPane.QUESTION_MESSAGE);
                if (fileName != null && !fileName.trim().isEmpty()) {
                    String status = fs.search(fileName.trim());
                    outputConsole.setText(status);
                }
            });

            btnRestoreFile.addActionListener(e -> {
                String status = fs.restore();
                outputConsole.setText(status);
            });

            btnViewStorage.addActionListener(e -> {
                outputConsole.setText(fs.viewStorage());
            });

            btnHistory.addActionListener(e -> {
                outputConsole.setText(fs.showHistory());
            });

            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}