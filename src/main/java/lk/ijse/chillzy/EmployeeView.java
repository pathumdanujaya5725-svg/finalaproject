package lk.ijse.chillzy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

public class EmployeeView {

    public static final String[] ROLES_ALL = {
            RoleAccess.OWNER, RoleAccess.MANAGER, RoleAccess.EMPLOYEE, RoleAccess.CASHIER};
    public static final String[] STATUSES = {"Active", "Pending", "Inactive"};

    public static class EmployeeRow {
        private final int id;
        private final String name;
        private final String role;
        private final String phone;
        private final String email;
        private final String status;
        private final String username;

        public EmployeeRow(int id, String name, String role, String phone,
                           String email, String status, String username) {
            this.id = id;
            this.name = name;
            this.role = role;
            this.phone = phone;
            this.email = email;
            this.status = status;
            this.username = username;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getRole() { return role; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
        public String getStatus() { return status; }
        public String getUsername() { return username; }
    }

    @SuppressWarnings("unchecked")
    public static VBox build() {
        VBox root;
        try {
            root = FXMLLoader.load(EmployeeView.class.getResource("/views/employee.fxml"));
        } catch (IOException e) {
            e.printStackTrace();
            return new VBox(new Label("Employee load error"));
        }

        TextField txtId = find(root, "txtId");
        TextField txtName = find(root, "txtName");
        ComboBox<String> cmbRole = find(root, "cmbRole");
        TextField txtPhone = find(root, "txtPhone");
        TextField txtEmail = find(root, "txtEmail");
        ComboBox<String> cmbStatus = find(root, "cmbStatus");
        TextField txtUsername = find(root, "txtUsername");
        PasswordField txtPassword = find(root, "txtPassword");
        Button btnSave = find(root, "btnSave");
        Button btnUpdate = find(root, "btnUpdate");
        Button btnDelete = find(root, "btnDelete");
        Button btnClear = find(root, "btnClear");
        TableView<EmployeeRow> table = find(root, "tblEmployees");

        boolean isOwner = RoleAccess.OWNER.equals(Session.getRole());

        
        cmbRole.setItems(FXCollections.observableArrayList(allowedRoles(isOwner)));
        cmbStatus.setItems(FXCollections.observableArrayList(STATUSES));
        cmbStatus.setValue("Active");

        ObservableList<EmployeeRow> data = FXCollections.observableArrayList();
        table.setItems(data);
        addColumns(table);
        loadEmployees(data);

        Runnable reset = () -> {
            txtId.clear();
            txtName.clear();
            cmbRole.setValue(null);
            txtPhone.clear();
            txtEmail.clear();
            cmbStatus.setValue("Active");
            txtUsername.clear();
            txtPassword.clear();
            table.getSelectionModel().clearSelection();
        };

       
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            txtName.setText(sel.getName());
            cmbRole.setValue(sel.getRole());
            txtPhone.setText(nz(sel.getPhone()));
            txtEmail.setText(nz(sel.getEmail()));
            cmbStatus.setValue(sel.getStatus());
            txtUsername.setText(sel.getUsername());
            txtPassword.clear();
        });

         btnSave.setOnAction(e -> {
            if (!txtId.getText().isEmpty()) {
                showError("This employee is already saved. Select it in the table to update.");
                return;
            }
            String error = validate(txtName, cmbRole, txtUsername, txtPassword, true, isOwner);
            if (error != null) {
                showError(error);
                return;
            }
            try {
                if (RoleAccess.MANAGER.equals(cmbRole.getValue()) && countByRole(RoleAccess.MANAGER) >= 2) {
                    showError("Maximum number of Managers (2) already exists.");
                    return;
                }
                if (usernameTaken(txtUsername.getText().trim(), -1)) {
                    showError("This username is already taken.");
                    return;
                }
                insertEmployee(txtName.getText().trim(), cmbRole.getValue(), txtPhone.getText().trim(),
                        txtEmail.getText().trim(), cmbStatus.getValue(),
                        txtUsername.getText().trim(), txtPassword.getText());
                showInfo("Employee saved.");
                reset.run();
                loadEmployees(data);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an employee from the table first.");
                return;
            }
            String error = validate(txtName, cmbRole, txtUsername, txtPassword, false, isOwner);
            if (error != null) {
                showError(error);
                return;
            }
            try {
                int id = Integer.parseInt(txtId.getText());
                if (usernameTaken(txtUsername.getText().trim(), id)) {
                    showError("This username is already taken.");
                    return;
                }
                updateEmployee(id, txtName.getText().trim(), cmbRole.getValue(), txtPhone.getText().trim(),
                        txtEmail.getText().trim(), cmbStatus.getValue(),
                        txtUsername.getText().trim(), txtPassword.getText());
                showInfo("Employee updated.");
                reset.run();
                loadEmployees(data);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an employee from the table first.");
                return;
            }
            int id = Integer.parseInt(txtId.getText());
            if (id == Session.getEmployeeId()) {
                showError("You cannot delete the account you are logged in with.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this employee?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                deleteEmployee(id);
                showInfo("Employee deleted.");
                reset.run();
                loadEmployees(data);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        return root;
    }

    // ---------- Validation ----------

    private static String validate(TextField name, ComboBox<String> role, TextField username,
                                   PasswordField password, boolean isNew, boolean isOwner) {
        if (name.getText().trim().isEmpty()) {
            return "Please enter the full name.";
        }
        if (role.getValue() == null) {
            return "Please select a role.";
        }
        if (RoleAccess.OWNER.equals(role.getValue()) && !isOwner) {
            return "Only the Owner can assign the Owner role.";
        }
        String user = username.getText().trim();
        if (user.isEmpty()) {
            return "Please enter a username.";
        }
        if (user.contains(" ")) {
            return "Username cannot contain spaces.";
        }
        if (isNew && password.getText().isEmpty()) {
            return "Please enter a password.";
        }
        if (!password.getText().isEmpty() && password.getText().length() < 4) {
            return "Password must be at least 4 characters.";
        }
        return null;
    }

    private static String[] allowedRoles(boolean isOwner) {
        if (isOwner) {
            return ROLES_ALL;
        }
        return new String[]{RoleAccess.MANAGER, RoleAccess.EMPLOYEE, RoleAccess.CASHIER};
    }

    // ---------- Database ----------

    private static boolean usernameTaken(String username, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM employees WHERE username = ? AND employee_id <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            pst.setInt(2, excludeId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void insertEmployee(String name, String role, String phone, String email,
                                       String status, String username, String password) throws SQLException {
        String sql = "INSERT INTO employees (name, role, phone, email, status, username, password) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, name);
            pst.setString(2, role);
            pst.setString(3, phone.isEmpty() ? null : phone);
            pst.setString(4, email.isEmpty() ? null : email);
            pst.setString(5, status);
            pst.setString(6, username);
            pst.setString(7, password);
            pst.executeUpdate();
        }
    }

   
    private static void updateEmployee(int id, String name, String role, String phone, String email,
                                       String status, String username, String password) throws SQLException {
        String sql = password.isEmpty()
                ? "UPDATE employees SET name=?, role=?, phone=?, email=?, status=?, username=? WHERE employee_id=?"
                : "UPDATE employees SET name=?, role=?, phone=?, email=?, status=?, username=?, password=? WHERE employee_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, name);
            pst.setString(2, role);
            pst.setString(3, phone.isEmpty() ? null : phone);
            pst.setString(4, email.isEmpty() ? null : email);
            pst.setString(5, status);
            pst.setString(6, username);
            if (password.isEmpty()) {
                pst.setInt(7, id);
            } else {
                pst.setString(7, password);
                pst.setInt(8, id);
            }
            pst.executeUpdate();
        }
    }

    private static void deleteEmployee(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("DELETE FROM employees WHERE employee_id = ?")) {
            pst.setInt(1, id);
            pst.executeUpdate();
        } catch (SQLException ex) {
            throw new SQLException("This employee is linked to existing orders or records and cannot be deleted. "
                    + "Set the status to Inactive instead.", ex);
        }
    }

    private static void loadEmployees(ObservableList<EmployeeRow> list) {
        list.clear();
        String sql = "SELECT employee_id, name, role, phone, email, status, username "
                + "FROM employees ORDER BY employee_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new EmployeeRow(
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7)));
            }
        } catch (SQLException e) {
            showError("Load error: " + e.getMessage());
        }
    }

    // ---------- Table columns ----------

    private static void addColumns(TableView<EmployeeRow> table) {
        TableColumn<EmployeeRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(70);

        TableColumn<EmployeeRow, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colName.setPrefWidth(200);

        TableColumn<EmployeeRow, String> colRole = new TableColumn<>("Role");
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colRole.setPrefWidth(140);

        TableColumn<EmployeeRow, String> colPhone = new TableColumn<>("Phone");
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colPhone.setPrefWidth(160);

        TableColumn<EmployeeRow, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colEmail.setPrefWidth(260);

        TableColumn<EmployeeRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setPrefWidth(120);

        TableColumn<EmployeeRow, String> colUser = new TableColumn<>("Username");
        colUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        colUser.setPrefWidth(180);

        table.getColumns().add(colId);
        table.getColumns().add(colName);
        table.getColumns().add(colRole);
        table.getColumns().add(colPhone);
        table.getColumns().add(colEmail);
        table.getColumns().add(colStatus);
        table.getColumns().add(colUser);
    }

    // ---------- Helpers ----------
    
      
    private static int countByRole(String role) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) FROM employees WHERE role = ?")) {
            pst.setString(1, role);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
    
    @SuppressWarnings("unchecked")
    private static <T extends Node> T find(Parent root, String id) {
        return (T) root.lookup("#" + id);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private static void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}