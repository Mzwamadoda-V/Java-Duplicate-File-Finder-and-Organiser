package duplicatefinder;

import javax.swing.*;
import java.awt.Desktop;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.CancellationException;

public class MainGUI extends JFrame {
    private Thread worker;
    private DuplicateFinder.Scan scan;
    private final Map<Integer,Path> rows = new HashMap<>();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();

    public MainGUI() {
        initComponents();
        setTitle("Duplicate File Finder and Organiser");
        resultList.setModel(listModel);
        progressBar.setStringPainted(true);
        deleteFilesButton.setText("Recycle selected");
        directoryField.setEditable(false);
        setSize(Math.max(790,getWidth()),Math.max(500,getHeight()));
        idle("Select a folder");
    }

    private void idle(String status) {
        worker = null;
        browseButton.setEnabled(true);
        searchButton.setEnabled(true);
        cancelButton.setEnabled(false);
        boolean ready = scan != null && !scan.groups().isEmpty();
        deleteFilesButton.setEnabled(ready);
        organiseButton.setEnabled(ready);
        progressBar.setIndeterminate(false);
        progressBar.setString(status);
    }

    private void reset() {
        scan = null;
        rows.clear();
        listModel.clear();
        progressBar.setValue(0);
    }

    private void busy(boolean scanning) {
        reset();
        browseButton.setEnabled(false);
        searchButton.setEnabled(false);
        cancelButton.setEnabled(scanning);
        deleteFilesButton.setEnabled(false);
        organiseButton.setEnabled(false);
        progressBar.setIndeterminate(true);
        progressBar.setString(scanning ? "Reading folders" : "Verifying files");
    }

    private void report(String title, String details) {
        JTextArea text = new JTextArea(details,12,56);
        text.setEditable(false);
        JOptionPane.showMessageDialog(this,new JScrollPane(text),title,JOptionPane.INFORMATION_MESSAGE);
    }

    private void display(DuplicateFinder.Scan result) {
        scan = result;
        int groupNumber = 0;
        for (var group : result.groups()) {
            listModel.addElement("Group " + (++groupNumber));
            for (Path p : group) {
                rows.put(listModel.size(),p);
                listModel.addElement("    " + p);
            }
        }
        idle(groupNumber + " duplicate groups | " + result.errors().size() + " skipped");
        if (!result.errors().isEmpty()) report("Skipped files",String.join("\n",result.errors()));
    }

    private void search() {
        if (worker != null) return;
        if (directoryField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this,"Select a folder first.");
            return;
        }
        Path folder = Path.of(directoryField.getText());
        busy(true);
        worker = new Thread(() -> {
            try {
                var result = DuplicateFinder.scan(folder,(done,total) -> {
                    if (done == 1 || done == total || done % Math.max(1,total/100)==0)
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setIndeterminate(false);
                            progressBar.setMaximum(total);
                            progressBar.setValue(done);
                            progressBar.setString(done+" / "+total+" candidates processed");
                        });
                });
                SwingUtilities.invokeLater(() -> {
                    if (worker.isInterrupted()) idle("Scan cancelled");
                    else display(result);
                });
            } catch (CancellationException ex) {
                SwingUtilities.invokeLater(() -> idle("Scan cancelled"));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> idle("Scan failed - "+ex.getMessage()));
            }
        });
        worker.start();
    }

    private void recycle(boolean automatic) {
        if (worker != null || scan == null) return;
        Set<Path> selected = new HashSet<>();
        if (automatic) {
            for (var group : scan.groups()) selected.addAll(group.subList(1,group.size()));
        } else {
            for (int i : resultList.getSelectedIndices()) if (rows.containsKey(i)) selected.add(rows.get(i));
        }
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this,"Select files first.");
            return;
        }
        Map<Path,Path> plan;
        try {
            plan = DuplicateFinder.plan(scan,selected);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,ex.getMessage());
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH)) {
            JOptionPane.showMessageDialog(this,"Recycle Bin unavailable. No files moved.");
            return;
        }
        StringBuilder summary = new StringBuilder();
        plan.forEach((file,keep) -> summary.append("Recycle  ").append(file).append("\nKeep     ").append(keep).append("\n\n"));
        JTextArea preview = new JTextArea(summary.toString(),12,56);
        preview.setEditable(false);
        preview.setCaretPosition(0);
        if (JOptionPane.showConfirmDialog(this,new JScrollPane(preview),
                "Move "+plan.size()+" file(s) to the Recycle Bin?",JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        busy(false);
        worker = new Thread(() -> {
            List<String> errors = new ArrayList<>();
            plan.forEach((file,keep) -> {
                try {
                    DuplicateFinder.moveVerified(file,keep,p -> Desktop.getDesktop().moveToTrash(p.toFile()));
                } catch (Exception ex) {
                    errors.add(file + " - " + ex.getMessage());
                }
            });
            SwingUtilities.invokeLater(() -> {
                idle("Scan again to refresh results");
                report("Operation complete","Moved "+(plan.size()-errors.size())+" of "+plan.size()+" files.\n"+String.join("\n",errors));
            });
        });
        worker.start();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        browseButton = new javax.swing.JButton();
        cancelButton = new javax.swing.JButton();
        searchButton = new javax.swing.JButton();
        progressBar = new javax.swing.JProgressBar();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        directoryField = new javax.swing.JTextField();
        deleteFilesButton = new javax.swing.JButton();
        organiseButton = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        resultList = new javax.swing.JList<>();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        browseButton.setText("Browse");
        browseButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                browseButtonActionPerformed(evt);
            }
        });

        cancelButton.setText("CANCEL");
        cancelButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cancelButtonActionPerformed(evt);
            }
        });

        searchButton.setText("Search Files");
        searchButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchButtonActionPerformed(evt);
            }
        });

        jLabel1.setText("                                               DUPLICATE FILE FINDER GROUP 34");

        jLabel2.setText("                                                                    DUPLICATE FILES");

        directoryField.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                directoryFieldActionPerformed(evt);
            }
        });

        deleteFilesButton.setText("DELETE Files");
        deleteFilesButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                deleteFilesButtonActionPerformed(evt);
            }
        });

        organiseButton.setText("Organise Files");
        organiseButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                organiseButtonActionPerformed(evt);
            }
        });

        jLabel3.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel3.setText("Directory:");

        resultList.setModel(listModel
        );
        jScrollPane1.setViewportView(resultList);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(progressBar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addComponent(searchButton, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 66, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(directoryField, javax.swing.GroupLayout.PREFERRED_SIZE, 385, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cancelButton, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(browseButton, javax.swing.GroupLayout.Alignment.TRAILING)))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                            .addComponent(organiseButton)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(deleteFilesButton))
                        .addGroup(layout.createSequentialGroup()
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 540, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 535, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(0, 0, Short.MAX_VALUE))))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(browseButton)
                        .addComponent(directoryField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(searchButton)
                    .addComponent(cancelButton))
                .addGap(18, 18, 18)
                .addComponent(progressBar, javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 274, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(organiseButton)
                    .addComponent(deleteFilesButton))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void browseButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_browseButtonActionPerformed
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION) {
            reset();
            directoryField.setText(chooser.getSelectedFile().getAbsolutePath());
            idle("Ready");
        }
    }//GEN-LAST:event_browseButtonActionPerformed

    private void searchButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_searchButtonActionPerformed
        search();
    }//GEN-LAST:event_searchButtonActionPerformed

    private void cancelButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cancelButtonActionPerformed
        if (worker != null) worker.interrupt();
    }//GEN-LAST:event_cancelButtonActionPerformed

    private void deleteFilesButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_deleteFilesButtonActionPerformed
        recycle(false);
    }//GEN-LAST:event_deleteFilesButtonActionPerformed

    private void organiseButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_organiseButtonActionPerformed
        recycle(true);
    }//GEN-LAST:event_organiseButtonActionPerformed

    private void directoryFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_directoryFieldActionPerformed
        search();
    }//GEN-LAST:event_directoryFieldActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton browseButton;
    private javax.swing.JButton cancelButton;
    private javax.swing.JButton deleteFilesButton;
    private javax.swing.JTextField directoryField;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JButton organiseButton;
    private javax.swing.JProgressBar progressBar;
    private javax.swing.JList<String> resultList;
    private javax.swing.JButton searchButton;
    // End of variables declaration//GEN-END:variables
}

