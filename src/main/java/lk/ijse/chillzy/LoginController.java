package lk.ijse.chillzy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

public class LoginController {

    private static final double PANEL_W = 760;
    private static final double PANEL_H = 560;

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private CheckBox chkRemember;
    @FXML private Button btnLogin;
    @FXML private Button btnCreateAccount;
    @FXML private VBox loginCard;

    @FXML
    public void initialize() {
        btnLogin.setOnAction(event -> handleLogin(event));
        txtPassword.setOnAction(event -> handleLogin(event));
        btnCreateAccount.setOnAction(event -> goToSignUp(event));

        javafx.application.Platform.runLater(this::setupLoginScreen);
    }

    private void setupLoginScreen() {
        if (!(loginCard.getParent() instanceof Pane)) return;
        Pane panel = (Pane) loginCard.getParent();
        if (!(panel.getParent() instanceof Pane)) return;
        Pane root = (Pane) panel.getParent();

        StyleUtil.attach(root, "login.css");
        StyleUtil.addClass(loginCard, "login-card");
        StyleUtil.addClass(txtUsername, "login-input");
        StyleUtil.addClass(txtPassword, "login-input");
        StyleUtil.addClass(btnLogin, "primary-button");
        StyleUtil.addClass(btnCreateAccount, "primary-button");

        moveIntoCard(btnLogin);
        moveIntoCard(btnCreateAccount);

        loginCard.setPrefHeight(Pane.USE_COMPUTED_SIZE);
        loginCard.setMinHeight(Pane.USE_COMPUTED_SIZE);
        loginCard.setMaxHeight(Pane.USE_COMPUTED_SIZE);

        AnchorPane.clearConstraints(panel);
        panel.setMinSize(PANEL_W, PANEL_H);
        panel.setPrefSize(PANEL_W, PANEL_H);
        panel.setMaxSize(PANEL_W, PANEL_H);

        Runnable center = () -> {
            panel.setLayoutX(Math.max(0, (root.getWidth() - PANEL_W) / 2));
            panel.setLayoutY(Math.max(0, (root.getHeight() - PANEL_H) / 2));
        };
        root.widthProperty().addListener((obs, o, n) -> center.run());
        root.heightProperty().addListener((obs, o, n) -> center.run());
        center.run();
    }

    private void moveIntoCard(Button btn) {
        if (btn == null) return;
        if (btn.getParent() instanceof Pane) {
            ((Pane) btn.getParent()).getChildren().remove(btn);
        }
        AnchorPane.clearConstraints(btn);
        if (!loginCard.getChildren().contains(btn)) {
            loginCard.getChildren().add(btn);
        }
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please enter both username and password.").showAndWait();
            return;
        }

        String sql = "SELECT employee_id, name, role, status FROM employees "
                + "WHERE username = ? AND password = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            pst.setString(2, password);

            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    new Alert(Alert.AlertType.ERROR, "Invalid username or password.").showAndWait();
                    return;
                }

                String status = rs.getString("status");
                if ("Pending".equalsIgnoreCase(status)) {
                    new Alert(Alert.AlertType.WARNING,
                            "Your account is waiting for approval. Please contact the Owner or Manager.").showAndWait();
                    return;
                }
                if (!"Active".equalsIgnoreCase(status)) {
                    new Alert(Alert.AlertType.ERROR, "Your account is inactive.").showAndWait();
                    return;
                }

                Session.start(rs.getInt("employee_id"), rs.getString("name"),
                        rs.getString("role"), status);
                openHome(rs.getString("name"), rs.getString("role"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void goToSignUp(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/views/register.fxml"));
            Chillzy.switchScene(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void openHome(String name, String role) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/home.fxml"));
            Parent root = loader.load();

            HomeController homeController = loader.getController();
            homeController.setUserInfo(name, role);

            Chillzy.switchScene(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}