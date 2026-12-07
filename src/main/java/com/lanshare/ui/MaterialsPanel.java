package com.lanshare.ui;
import com.lanshare.models.ClassroomMaterial;
import javax.swing.*;
import java.awt.*;
import javax.swing.table.DefaultTableModel;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

interface Gateway {
    List<ClassroomMaterial> listMaterials() throws Exception;
    void uploadMaterial(File file, String title) throws Exception;
    void deleteMaterial(String materialId) throws Exception;
    void downloadMaterial(String materialId, File destination) throws Exception;
}

public class MaterialsPanel extends JPanel{
    private final Gateway gateway;
    private final boolean instructorMode;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final List<ClassroomMaterial> current = new ArrayList<>();
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton uploadButton = new JButton("Upload");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton downloadButton = new JButton("Download");
    private final JButton refreshButton = new JButton("Refresh");

    public MaterialsPanel(Gateway gateway, boolean instructorMode) {
        this.gateway = gateway;
        this.instructorMode = instructorMode;
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new DefaultTableModel(new Object[]{"Title", "File"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        if (instructorMode) {
            toolbar.add(uploadButton);
            toolbar.add(deleteButton);
        }
        toolbar.add(downloadButton);
        toolbar.add(refreshButton);

        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        uploadButton.addActionListener(e -> onUpload());
        deleteButton.addActionListener(e -> onDelete());
        downloadButton.addActionListener(e -> onDownload());
        refreshButton.addActionListener(e -> reload());

        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        updateButtons();
        reload();
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        deleteButton.setEnabled(selected);
        downloadButton.setEnabled(selected);
    }

    private void setBusy(boolean busy, String message) {
        uploadButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        if (busy) {
            deleteButton.setEnabled(false);
            downloadButton.setEnabled(false);
        } else {
            updateButtons();
        }
        statusLabel.setText(message == null ? " " : message);
    }

    private ClassroomMaterial selectedMaterial() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= current.size()) {
            return null;
        }
        return current.get(row);
    }

    public void reload() {
        setBusy(true, "Loading materials...");
        new SwingWorker<List<ClassroomMaterial>, Void>() {
            @Override
            protected List<ClassroomMaterial> doInBackground() throws Exception {
                return gateway.listMaterials();
            }

            @Override
            protected void done() {
                try {
                    List<ClassroomMaterial> result = get();
                    current.clear();
                    current.addAll(result);
                    tableModel.setRowCount(0);
                    for (ClassroomMaterial m : current) {
                        tableModel.addRow(new Object[]{m.getTitle(), m.getFileName()});
                    }
                    setBusy(false, current.size() + " material(s)");
                } catch (Exception ex) {
                    setBusy(false, " ");
                    showError("Could not load materials", ex);
                }
            }
        }.execute();
    }

    private void onUpload() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a file to upload");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        String title = JOptionPane.showInputDialog(this, "Material title:", file.getName());
        if (title == null || title.trim().isEmpty()) {
            return;
        }
        String finalTitle = title.trim();

        setBusy(true, "Uploading " + file.getName() + "...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                gateway.uploadMaterial(file, finalTitle);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Uploaded.");
                    reload();
                } catch (Exception ex) {
                    setBusy(false, " ");
                    showError("Upload failed", ex);
                }
            }
        }.execute();
    }

    private void onDelete() {
        ClassroomMaterial material = selectedMaterial();
        if (material == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete \"" + material.getTitle() + "\"?",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        setBusy(true, "Deleting...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                gateway.deleteMaterial(material.getMaterialId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Deleted.");
                    reload();
                } catch (Exception ex) {
                    setBusy(false, " ");
                    showError("Delete failed", ex);
                }
            }
        }.execute();
    }

    private void onDownload() {
        ClassroomMaterial material = selectedMaterial();
        if (material == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save material as");
        chooser.setSelectedFile(new File(material.getFileName()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destination = chooser.getSelectedFile();

        setBusy(true, "Downloading...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                gateway.downloadMaterial(material.getMaterialId(), destination);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Saved to " + destination.getName());
                } catch (Exception ex) {
                    setBusy(false, " ");
                    showError("Download failed", ex);
                }
            }
        }.execute();
    }

    private void showError(String title, Exception ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        JOptionPane.showMessageDialog(this, cause.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }
}