package lk.ijse.chillzy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class RegisterController {

    @FXML private TextField txtFullName;
    @FXML private TextField txtPhone;
    @FXML private TextField txtEmail;
    @FXML private ComboBox<String> cmbRole;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirm;
    @FXML private Button btnRegister;
    @FXML private Button btnBack;

   @FXML
public void initialize() {
    cmbRole.getItems().addAll(RoleAccess.EMPLOYEE, RoleAccess.CASHIER, RoleAccess.MANAGER);
    cmbRole.setValue(RoleAccess.EMPLOYEE);

    btnRegister.setOnAction(e -> handleRegister());
    btnBack.setOnAction(e -> backToLogin());

    
    Platform.runLater(this::fillWindow);
}

private void fillWindow() {
    Scene scene = txtFullName.getScene();
    if (scene == null) {
        return;
    }
    Parent root = scene.getRoot();

    
    if (root instanceof Region) {
        Region region = (Region) root;
        region.prefWidthProperty().bind(scene.widthProperty());
        region.prefHeightProperty().bind(scene.heightProperty());
    }

    StyleUtil.attach(root, "login.css");

   
    if (scene.getWindow() instanceof Stage) {
        ((Stage) scene.getWindow()).setMaximized(true);
    }
}

    private void handleRegister() {
        String name = txtFullName.getText().trim();
        String phone = txtPhone.getText().trim();
        String email = txtEmail.getText().trim();
        String role = cmbRole.getValue();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();
        String confirm = txtConfirm.getText();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty()) {
            showWarning("Full name, username, and password are required.");
            return;
        }
        if (username.contains(" ")) {
            showWarning("Username cannot contain spaces.");
            return;
        }
        if (password.length() < 4) {
            showWarning("Password must be at least 4 characters.");
            return;
        }
        if (!password.equals(confirm)) {
            showWarning("Passwords do not match.");
            return;
        }
        if (role == null) {
            showWarning("Select a role.");
            return;
        }

        try {
            if (usernameExists(username)) {
                showWarning("This username is already taken. Please choose another.");
                return;
            }
            insertPending(name, phone, email, role, username, password);
          new Alert(Alert.AlertType.INFORMATION,
        "Account created. The Owner or Manager must approve it before you can log in.").showAndWait();
            backToLogin();
        } catch (SQLException ex) {
            showWarning("Database error: " + ex.getMessage());
        }
    }

    private boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM employees WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void insertPending(String name, String phone, String email,
                               String role, String username, String password) throws SQLException {
        String sql = "INSERT INTO employees (name, role, phone, email, status, username, password) "
                + "VALUES (?, ?, ?, ?, 'Pending', ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, name);
            pst.setString(2, role);
            pst.setString(3, phone.isEmpty() ? null : phone);
            pst.setString(4, email.isEmpty() ? null : email);
            pst.setString(5, username);
            pst.setString(6, password);
            pst.executeUpdate();
        }
    }

    private void backToLogin() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
            Chillzy.switchScene(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showWarning(String message) {
        new Alert(Alert.AlertType.WARNING, message).showAndWait();
    }
}