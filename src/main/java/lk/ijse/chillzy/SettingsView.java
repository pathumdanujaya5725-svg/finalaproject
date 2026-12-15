package lk.ijse.chillzy;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class SettingsView {

    // Backup settings
    private static final String MYSQLDUMP = "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe";
    private static final String DB_NAME = "chillzy";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "Chillzy123";
    private static final String BACKUP_DIR_NAME = "ChillzyBackups";

    private static final String TEXT_STYLE = "-fx-text-fill: #1f2d2a;";
    private static final String TITLE_STYLE = "-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0B3B33;";
    private static final String SECTION_STYLE = "-fx-background-color: white; -fx-background-radius: 10; "
            + "-fx-padding: 18; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 8, 0, 0, 2);";

    
    public static class EmpRow {
        final int id;
        final String name;
        final String username;
        final String role;
        final String phone;
        final String email;
        final String status;

        EmpRow(int id, String name, String username, String role, String phone, String email, String status) {
            this.id = id;
            this.name = name;
            this.username = username;
            this.role = role;
            this.phone = phone;
            this.email = email;
            this.status = status;
        }

        @Override
        public String toString() {
            return name + " (" + role + ")";
        }
    }

    public static ScrollPane build() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(28));
        content.setStyle("-fx-background-color: #e9e4df;");

        Label title = new Label("Settings");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        content.getChildren().addAll(
                title,
                buildAppearanceSection(),
                buildProfileSection(),
                buildPasswordSection(),
                buildBackupSection(),
                buildLogoutSection());

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background: #e9e4df; -fx-background-color: #e9e4df;");
        return scroll;
    }

    // ---------- Appearance (Dark mode) ----------

    private static VBox buildAppearanceSection() {
        Label heading = new Label("Appearance");
        heading.setStyle(TITLE_STYLE);

        ToggleButton tglDark = new ToggleButton();
        tglDark.getStyleClass().addAll("btn", "btn-primary");
        tglDark.setSelected(ThemeManager.isDark());
        tglDark.setText(tglDark.isSelected() ? "Dark mode: On" : "Dark mode: Off");

        tglDark.setOnAction(e -> {
            boolean dark = tglDark.isSelected();
            ThemeManager.setDark(dark);
            tglDark.setText(dark ? "Dark mode: On" : "Dark mode: Off");

            
            if (tglDark.getScene() != null) {
                ThemeManager.applyTheme(tglDark.getScene().getRoot());
            }
        });

        Label hint = new Label("Changing dark mode updates every screen in the app.");
        hint.setStyle(TEXT_STYLE);

        VBox box = new VBox(10, heading, tglDark, hint);
        box.setStyle(SECTION_STYLE);
        return box;
    }

    // ---------- Profile ----------

    private static VBox buildProfileSection() {
        Label heading = new Label("Profile");
        heading.setStyle(TITLE_STYLE);

        ObservableList<EmpRow> employees = loadEmployees();

        ComboBox<EmpRow> cmbEmployee = new ComboBox<>(employees);
        cmbEmployee.setPromptText("Select employee");
        cmbEmployee.setPrefWidth(380);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(8);

        cmbEmployee.valueProperty().addListener((obs, oldV, sel) -> showProfile(grid, sel));

      
        for (EmpRow r : employees) {
            if (r.id == Session.getEmployeeId()) {
                cmbEmployee.setValue(r);
                break;
            }
        }
        showProfile(grid, cmbEmployee.getValue());

        VBox box = new VBox(12, heading, cmbEmployee, grid);
        box.setStyle(SECTION_STYLE);
        return box;
    }

    private static void showProfile(GridPane grid, EmpRow r) {
        grid.getChildren().clear();
        if (r == null) {
            return;
        }
        String[] keys = {"Name", "Username", "Role", "Status", "Phone", "Email"};
        String[] vals = {r.name, r.username, r.role, r.status, r.phone, r.email};

        for (int i = 0; i < keys.length; i++) {
            Label key = new Label(keys[i] + ":");
            key.setStyle(TEXT_STYLE + " -fx-font-weight: bold;");

            Label val = new Label(vals[i]);
            val.setStyle(TEXT_STYLE);

            grid.add(key, 0, i);
            grid.add(val, 1, i);
        }
    }

    private static ObservableList<EmpRow> loadEmployees() {
        ObservableList<EmpRow> list = FXCollections.observableArrayList();
        String sql = "SELECT employee_id, name, username, role, phone, email, status FROM employees "
                + "ORDER BY FIELD(role, 'Owner', 'Manager', 'Cashier', 'Employee'), name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new EmpRow(
                        rs.getInt(1),
                        nz(rs.getString(2)),
                        nz(rs.getString(3)),
                        nz(rs.getString(4)),
                        nz(rs.getString(5)),
                        nz(rs.getString(6)),
                        nz(rs.getString(7))));
            }
        } catch (SQLException e) {
            showError("Employee load error: " + e.getMessage());
        }
        return list;
    }

    // ---------- Change password ----------

    private static VBox buildPasswordSection() {
        Label heading = new Label("Change password");
        heading.setStyle(TITLE_STYLE);

        PasswordField txtCurrent = new PasswordField();
        txtCurrent.setPromptText("Current password");
        txtCurrent.setPrefWidth(300);

        PasswordField txtNew = new PasswordField();
        txtNew.setPromptText("New password (min 4 characters)");
        txtNew.setPrefWidth(300);

        PasswordField txtConfirm = new PasswordField();
        txtConfirm.setPromptText("Confirm new password");
        txtConfirm.setPrefWidth(300);

        Button btnChange = new Button("Change password");
        btnChange.getStyleClass().addAll("btn", "btn-primary");

        btnChange.setOnAction(e -> {
            String current = txtCurrent.getText();
            String newPass = txtNew.getText();
            String confirm = txtConfirm.getText();

            if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
                showError("Please fill all password fields.");
                return;
            }
            if (newPass.length() < 4) {
                showError("New password must be at least 4 characters.");
                return;
            }
            if (!newPass.equals(confirm)) {
                showError("New password and confirm password do not match.");
                return;
            }
            try {
                if (!currentPasswordMatches(current)) {
                    showError("Current password is incorrect.");
                    return;
                }
                updatePassword(newPass);
                txtCurrent.clear();
                txtNew.clear();
                txtConfirm.clear();
                showInfo("Password changed successfully.");
            } catch (SQLException ex) {
                showError("Password change error: " + ex.getMessage());
            }
        });

        VBox box = new VBox(10, heading, txtCurrent, txtNew, txtConfirm, btnChange);
        box.setStyle(SECTION_STYLE);
        return box;
    }

    private static boolean currentPasswordMatches(String current) throws SQLException {
        String sql = "SELECT password FROM employees WHERE employee_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, Session.getEmployeeId());
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() && current.equals(rs.getString(1));
            }
        }
    }

    private static void updatePassword(String newPass) throws SQLException {
        String sql = "UPDATE employees SET password = ? WHERE employee_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, newPass);
            pst.setInt(2, Session.getEmployeeId());
            pst.executeUpdate();
        }
    }

    // ---------- Backup ----------

    private static VBox buildBackupSection() {
        Label heading = new Label("Database backup");
        heading.setStyle(TITLE_STYLE);

        Label lblInfo = new Label("Backup folder: " + backupDir().getAbsolutePath());
        lblInfo.setStyle(TEXT_STYLE);

        Button btnBackup = new Button("Backup now");
        btnBackup.getStyleClass().addAll("btn", "btn-primary");

        btnBackup.setOnAction(e -> {
            try {
                File file = runBackup();
                showInfo("Backup saved:\n" + file.getAbsolutePath());
            } catch (IOException | InterruptedException ex) {
                showError("Backup error: " + ex.getMessage());
            }
        });

        VBox box = new VBox(10, heading, lblInfo, btnBackup);
        box.setStyle(SECTION_STYLE);
        return box;
    }

    private static File backupDir() {
        File dir = new File(System.getProperty("user.home"), "Documents" + File.separator + BACKUP_DIR_NAME);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static File runBackup() throws IOException, InterruptedException {
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        File out = new File(backupDir(), "chillzy_" + stamp + ".sql");

        ProcessBuilder pb = new ProcessBuilder(
                MYSQLDUMP,
                "-u", DB_USER,
                "--result-file=" + out.getAbsolutePath(),
                DB_NAME);
        pb.environment().put("MYSQL_PWD", DB_PASS);
        pb.redirectErrorStream(true);

        Process process = pb.start();
        String output;
        try (InputStream in = process.getInputStream()) {
            output = new String(in.readAllBytes());
        }
        int exit = process.waitFor();

        if (exit != 0 || !out.exists() || out.length() == 0) {
            throw new IOException("mysqldump failed (exit " + exit + "). " + output.trim());
        }
        return out;
    }

    // ---------- Logout ----------

    private static VBox buildLogoutSection() {
        Button btnLogout = new Button("Logout");
        btnLogout.getStyleClass().addAll("btn", "btn-danger");

        btnLogout.setOnAction(e -> {
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Logout now?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                Session.clear();
                Parent root = FXMLLoader.load(SettingsView.class.getResource("/views/login.fxml"));
                Chillzy.switchScene(root);
            } catch (IOException ex) {
                showError("Logout error: " + ex.getMessage());
            }
        });

        VBox box = new VBox(10, btnLogout);
        box.setStyle(SECTION_STYLE);
        return box;
    }

    // ---------- Helpers ----------

    private static String nz(String s) {
        return s == null || s.trim().isEmpty() ? "-" : s;
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private static void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}