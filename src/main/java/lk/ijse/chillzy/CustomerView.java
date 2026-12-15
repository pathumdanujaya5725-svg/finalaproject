package lk.ijse.chillzy;


import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class CustomerView {

    public static class Customer {
        private final int id;
        private final String name;
        private final String phone;
        private final String email;
        private final String address;
        private final String accountDetails;

        public Customer(int id, String name, String phone, String email, String address, String accountDetails) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.email = email;
            this.address = address;
            this.accountDetails = accountDetails;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getPhone() {
            return phone;
        }

        public String getEmail() {
            return email;
        }

        public String getAddress() {
            return address;
        }

        public String getAccountDetails() {
            return accountDetails;
        }
    }

    public static VBox build() {
        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("ID");
        txtId.setPrefWidth(70);

        TextField txtName = new TextField();
        txtName.setPromptText("Customer name");
        txtName.setPrefWidth(200);

        TextField txtPhone = new TextField();
        txtPhone.setPromptText("Phone");
        txtPhone.setPrefWidth(150);

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Email");
        txtEmail.setPrefWidth(200);

        TextField txtAddress = new TextField();
        txtAddress.setPromptText("Address");
        txtAddress.setPrefWidth(250);

        TextField txtAccount = new TextField();
        txtAccount.setPromptText("Account details");
        txtAccount.setPrefWidth(250);

        Button btnSave = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");

        TableView<Customer> table = new TableView<>();

        TableColumn<Customer, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<Customer, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colName.setPrefWidth(160);

        TableColumn<Customer, String> colPhone = new TableColumn<>("Phone");
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colPhone.setPrefWidth(120);

        TableColumn<Customer, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colEmail.setPrefWidth(180);

        TableColumn<Customer, String> colAddress = new TableColumn<>("Address");
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colAddress.setPrefWidth(200);

        TableColumn<Customer, String> colAccount = new TableColumn<>("Account Details");
        colAccount.setCellValueFactory(new PropertyValueFactory<>("accountDetails"));
        colAccount.setPrefWidth(200);

        table.getColumns().add(colId);
        table.getColumns().add(colName);
        table.getColumns().add(colPhone);
        table.getColumns().add(colEmail);
        table.getColumns().add(colAddress);
        table.getColumns().add(colAccount);

        ObservableList<Customer> data = FXCollections.observableArrayList();
        table.setItems(data);
        VBox.setVgrow(table, Priority.ALWAYS);

        loadCustomers(data);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, sel) -> {
            if (sel != null) {
                txtId.setText(String.valueOf(sel.getId()));
                txtName.setText(sel.getName());
                txtPhone.setText(sel.getPhone());
                txtEmail.setText(sel.getEmail());
                txtAddress.setText(sel.getAddress());
                txtAccount.setText(sel.getAccountDetails());
            }
        });

        btnSave.setOnAction(e -> {
            String name = txtName.getText().trim();
            if (name.isEmpty()) {
                showError("Please enter a customer name.");
                return;
            }
            String sql = "INSERT INTO customers (name, phone, email, address, account_details) VALUES (?, ?, ?, ?, ?)";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, name);
                pst.setString(2, txtPhone.getText().trim());
                pst.setString(3, txtEmail.getText().trim());
                pst.setString(4, txtAddress.getText().trim());
                pst.setString(5, txtAccount.getText().trim());
                pst.executeUpdate();
                clearForm(txtId, txtName, txtPhone, txtEmail, txtAddress, txtAccount, table);
                loadCustomers(data);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a customer from the table first.");
                return;
            }
            String name = txtName.getText().trim();
            if (name.isEmpty()) {
                showError("Please enter a customer name.");
                return;
            }
            String sql = "UPDATE customers SET name = ?, phone = ?, email = ?, address = ?, account_details = ? WHERE customer_id = ?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, name);
                pst.setString(2, txtPhone.getText().trim());
                pst.setString(3, txtEmail.getText().trim());
                pst.setString(4, txtAddress.getText().trim());
                pst.setString(5, txtAccount.getText().trim());
                pst.setInt(6, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                clearForm(txtId, txtName, txtPhone, txtEmail, txtAddress, txtAccount, table);
                loadCustomers(data);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a customer from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this customer?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("DELETE FROM customers WHERE customer_id = ?")) {
                pst.setInt(1, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                clearForm(txtId, txtName, txtPhone, txtEmail, txtAddress, txtAccount, table);
                loadCustomers(data);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> clearForm(txtId, txtName, txtPhone, txtEmail, txtAddress, txtAccount, table));

        HBox row1 = new HBox(10, txtId, txtName, txtPhone);
        HBox row2 = new HBox(10, txtEmail, txtAddress, txtAccount);
        HBox row3 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear);
        VBox form = new VBox(8, row1, row2, row3);

        Label title = new Label("Customer");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        VBox root = new VBox(15, title, form, table);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void clearForm(TextField txtId, TextField txtName, TextField txtPhone,
                                  TextField txtEmail, TextField txtAddress, TextField txtAccount,
                                  TableView<Customer> table) {
        txtId.clear();
        txtName.clear();
        txtPhone.clear();
        txtEmail.clear();
        txtAddress.clear();
        txtAccount.clear();
        table.getSelectionModel().clearSelection();
    }

    private static void loadCustomers(ObservableList<Customer> data) {
        data.clear();
        String sql = "SELECT customer_id, name, phone, email, address, account_details FROM customers ORDER BY customer_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                data.add(new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("name"),
                        nz(rs.getString("phone")),
                        nz(rs.getString("email")),
                        nz(rs.getString("address")),
                        nz(rs.getString("account_details"))));
            }
        } catch (SQLException e) {
            showError("Load error: " + e.getMessage());
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}