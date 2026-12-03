package com.group_finity.mascot.license;

import com.group_finity.mascot.DPIManager;
import com.group_finity.mascot.Main;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.ResourceBundle;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class LicenseActivationDialog extends JDialog {
   private static final Logger logger = Logger.getLogger(LicenseActivationDialog.class.getName());
   private JTextArea keyTextArea;
   private JButton activateButton;
   private JButton clearButton;
   private JButton cancelButton;
   private JButton deactivateButton;
   private JLabel statusLabel;
   private JLabel currentLicenseLabel;
   private JProgressBar progressBar;
   private JTabbedPane tabbedPane;
   private boolean licenseActivated = false;
   private ResourceBundle languageBundle = Main.getInstance().getLanguageBundle();

   public LicenseActivationDialog(Frame parent) {
      super(parent, "License Activation", true);
      this.initComponents();
      this.applyDPIScaling();
      this.setLocationRelativeTo(parent);
      this.setDefaultCloseOperation(2);
   }

   private void initComponents() {
      this.setLayout(new BorderLayout());
      int scaledWidth = DPIManager.scaleWidth(600);
      int scaledHeight = DPIManager.scaleHeight(500);
      this.setSize(scaledWidth, scaledHeight);
      this.setLocationRelativeTo(this.getParent());
      JPanel topPanel = new JPanel(new BorderLayout());
      topPanel.setBorder(BorderFactory.createTitledBorder(this.languageBundle.getString("CurrentLicense")));
      this.currentLicenseLabel = new JLabel();
      this.currentLicenseLabel.setFont(new Font("SansSerif", 1, DPIManager.scaleFontSize(12)));
      topPanel.add(this.currentLicenseLabel, "Center");
      this.tabbedPane = new JTabbedPane();
      JPanel activationPanel = this.createActivationPanel();
      this.tabbedPane.addTab(this.languageBundle.getString("ActivateLicense"), activationPanel);

      JPanel bottomPanel = this.createBottomPanel();
      this.add(topPanel, "North");
      this.add(this.tabbedPane, "Center");
      this.add(bottomPanel, "South");
      this.getRootPane().setDefaultButton(this.activateButton);
   }

   private JPanel createActivationPanel() {
      JPanel panel = new JPanel(new BorderLayout());
      JPanel inputPanel = new JPanel(new BorderLayout());
      inputPanel.setBorder(BorderFactory.createTitledBorder(this.languageBundle.getString("EnterLicenseKey")));
      this.keyTextArea = new JTextArea(6, 40);
      this.keyTextArea.setFont(new Font("Monospaced", 0, DPIManager.scaleFontSize(11)));
      this.keyTextArea.setLineWrap(true);
      this.keyTextArea.setWrapStyleWord(false);
      int scaledPadding = DPIManager.scaleWidth(5);
      this.keyTextArea.setBorder(BorderFactory.createEmptyBorder(scaledPadding, scaledPadding, scaledPadding, scaledPadding));
      JScrollPane scrollPane = new JScrollPane(this.keyTextArea);
      inputPanel.add(scrollPane, "Center");
      JPanel statusPanel = new JPanel(new BorderLayout());
      this.statusLabel = new JLabel(" ");
      this.statusLabel.setFont(new Font("SansSerif", 0, DPIManager.scaleFontSize(11)));
      this.progressBar = new JProgressBar();
      this.progressBar.setIndeterminate(false);
      this.progressBar.setVisible(false);
      statusPanel.add(this.statusLabel, "Center");
      statusPanel.add(this.progressBar, "South");
      inputPanel.add(statusPanel, "South");
      panel.add(inputPanel, "Center");
      return panel;
   }


   private JPanel createBottomPanel() {
      JPanel bottomPanel = new JPanel(new FlowLayout(1, 10, 5));
      this.activateButton = new JButton(this.languageBundle.getString("ActivateLicense"));
      this.activateButton.addActionListener(new ActivateAction());
      this.clearButton = new JButton(this.languageBundle.getString("Clear"));
      this.clearButton.addActionListener((e) -> {
         // Key signing is an offline publisher tool (tools/license-signer); the product only verifies.
         this.keyTextArea.setText("");
         this.statusLabel.setText(" ");
      });
      JButton deactivateButton = new JButton(this.languageBundle.getString("DeactivateLicense"));
      this.deactivateButton = deactivateButton;
      deactivateButton.addActionListener((e) -> {
         int result = JOptionPane.showConfirmDialog(this, this.languageBundle.getString("DeactivateConfirmMessage"), this.languageBundle.getString("ConfirmDeactivation"), 0);
         if (result == 0) {
            LicenseManager.getInstance().clearActivation();
            this.updateCurrentLicenseDisplay();
            this.statusLabel.setText(this.languageBundle.getString("LicenseDeactivatedSuccessfully"));
            this.statusLabel.setForeground(Color.BLUE);
            if (LicenseManager.getInstance().getCurrentLicenseLevel() != LicenseLevel.SPECIAL_KEY && this.tabbedPane.getTabCount() > 1) {
               this.tabbedPane.removeTabAt(1);
            }
         }

      });
      this.cancelButton = new JButton(this.languageBundle.getString("Close"));
      this.cancelButton.addActionListener((e) -> this.dispose());
      Dimension buttonSize = new Dimension(130, 26);
      this.activateButton.setMaximumSize(buttonSize);
      this.activateButton.setMinimumSize(new Dimension(95, 23));
      this.activateButton.setPreferredSize(buttonSize);
      this.clearButton.setMaximumSize(buttonSize);
      this.clearButton.setMinimumSize(new Dimension(95, 23));
      this.clearButton.setPreferredSize(buttonSize);
      deactivateButton.setMaximumSize(buttonSize);
      deactivateButton.setMinimumSize(new Dimension(95, 23));
      deactivateButton.setPreferredSize(buttonSize);
      this.cancelButton.setMaximumSize(buttonSize);
      this.cancelButton.setMinimumSize(new Dimension(95, 23));
      this.cancelButton.setPreferredSize(buttonSize);
      bottomPanel.add(this.activateButton);
      bottomPanel.add(this.clearButton);
      bottomPanel.add(deactivateButton);
      bottomPanel.add(this.cancelButton);
      return bottomPanel;
   }

   private void updateCurrentLicenseDisplay() {
      LicenseManager manager = LicenseManager.getInstance();
      LicenseLevel level = manager.getCurrentLicenseLevel();
      String statusInfo = manager.getLicenseStatusInfo();
      this.currentLicenseLabel.setText(statusInfo);
      switch (level) {
         case NO_KEY -> this.currentLicenseLabel.setForeground(Color.GRAY);
         case ADVANCED_KEY -> this.currentLicenseLabel.setForeground(new Color(0, 150, 0));
         case SPECIAL_KEY -> this.currentLicenseLabel.setForeground(new Color(150, 0, 150));
      }

   }

   public boolean isLicenseActivated() {
      return this.licenseActivated;
   }

   public static void showDialog(Frame parent, ResourceBundle languageBundle) {
      LicenseActivationDialog dialog = new LicenseActivationDialog(parent);
      dialog.setVisible(true);
   }

   private void applyDPIScaling() {
      float menuScaling = Float.parseFloat(Main.getInstance().getProperties().getProperty("MenuDPI", "96")) / 96.0F;
      Dimension preferredSize = this.getContentPane().getPreferredSize();
      this.getContentPane().setPreferredSize(new Dimension((int)((float)preferredSize.width * menuScaling), (int)((float)preferredSize.height * menuScaling)));
      this.activateButton.setPreferredSize(new Dimension((int)((float)this.activateButton.getPreferredSize().width * menuScaling), (int)((float)this.activateButton.getPreferredSize().height * menuScaling)));
      this.clearButton.setPreferredSize(new Dimension((int)((float)this.clearButton.getPreferredSize().width * menuScaling), (int)((float)this.clearButton.getPreferredSize().height * menuScaling)));
      this.deactivateButton.setPreferredSize(new Dimension((int)((float)this.deactivateButton.getPreferredSize().width * menuScaling), (int)((float)this.deactivateButton.getPreferredSize().height * menuScaling)));
      this.cancelButton.setPreferredSize(new Dimension((int)((float)this.cancelButton.getPreferredSize().width * menuScaling), (int)((float)this.cancelButton.getPreferredSize().height * menuScaling)));

      if (this.keyTextArea != null) {
         Font currentFont = this.keyTextArea.getFont();
         if (currentFont != null) {
            this.keyTextArea.setFont(currentFont.deriveFont((float)currentFont.getSize() * menuScaling));
         }
      }


      this.pack();
   }

   private class ActivateAction implements ActionListener {
      public void actionPerformed(ActionEvent e) {
         final String keyText = LicenseActivationDialog.this.keyTextArea.getText().trim();
         if (keyText.isEmpty()) {
            JOptionPane.showMessageDialog(LicenseActivationDialog.this, LicenseActivationDialog.this.languageBundle.getString("EnterLicenseKey"), LicenseActivationDialog.this.languageBundle.getString("InvalidInput"), 2);
            LicenseActivationDialog.this.keyTextArea.requestFocus();
         } else {
            LicenseActivationDialog.this.activateButton.setEnabled(false);
            LicenseActivationDialog.this.clearButton.setEnabled(false);
            LicenseActivationDialog.this.progressBar.setVisible(true);
            LicenseActivationDialog.this.progressBar.setIndeterminate(true);
            LicenseActivationDialog.this.statusLabel.setText(LicenseActivationDialog.this.languageBundle.getString("ValidationInProgress"));
            LicenseActivationDialog.this.statusLabel.setForeground(Color.BLUE);
            SwingWorker<Boolean, Void> worker = new SwingWorker() {
               protected Boolean doInBackground() throws Exception {
                  Thread.sleep(1000L);
                  return LicenseManager.getInstance().validateKey(keyText);
               }

               protected void done() {
                  try {
                     boolean isValid = (Boolean)this.get();
                     if (isValid) {
                        LicenseActivationDialog.this.statusLabel.setText(LicenseActivationDialog.this.languageBundle.getString("LicenseActivatedSuccessfully"));
                        LicenseActivationDialog.this.statusLabel.setForeground(new Color(0, 150, 0));
                        LicenseActivationDialog.this.licenseActivated = true;
                        LicenseActivationDialog.this.updateCurrentLicenseDisplay();
                        LicenseActivationDialog.this.keyTextArea.setText("");
                        LicenseManager manager = LicenseManager.getInstance();
                        JOptionPane.showMessageDialog(LicenseActivationDialog.this, String.format("%s\n\n%s: %s\n%s: %d", LicenseActivationDialog.this.languageBundle.getString("LicenseActivatedSuccessfully"), LicenseActivationDialog.this.languageBundle.getString("LicenseStatus"), manager.getCurrentLicenseLevel().getDisplayName(), LicenseActivationDialog.this.languageBundle.getString("DaysRemaining"), manager.getDaysRemaining()), LicenseActivationDialog.this.languageBundle.getString("Success"), 1);
                     } else {
                        LicenseActivationDialog.this.statusLabel.setText(LicenseActivationDialog.this.languageBundle.getString("InvalidLicenseKey"));
                        LicenseActivationDialog.this.statusLabel.setForeground(Color.RED);
                        JOptionPane.showMessageDialog(LicenseActivationDialog.this, LicenseActivationDialog.this.languageBundle.getString("InvalidLicenseKey") + "\n\n" + LicenseActivationDialog.this.languageBundle.getString("EnterLicenseKey"), LicenseActivationDialog.this.languageBundle.getString("InvalidLicenseKey"), 0);
                     }
                  } catch (Exception ex) {
                     LicenseActivationDialog.logger.severe("Error during license activation: " + ex.getMessage());
                     LicenseActivationDialog.this.statusLabel.setText("Error occurred during activation.");
                     LicenseActivationDialog.this.statusLabel.setForeground(Color.RED);
                     JOptionPane.showMessageDialog(LicenseActivationDialog.this, "An error occurred during license activation:\n" + ex.getMessage(), "Activation Error", 0);
                  } finally {
                     LicenseActivationDialog.this.activateButton.setEnabled(true);
                     LicenseActivationDialog.this.clearButton.setEnabled(true);
                     LicenseActivationDialog.this.progressBar.setVisible(false);
                     LicenseActivationDialog.this.progressBar.setIndeterminate(false);
                  }

               }
            };
            worker.execute();
         }
      }
   }

}
