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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ServiceRequestView {

    private static final String[] TYPE_OPTIONS = {"Alteration", "Tailoring", "Resizing", "Repair", "Custom Design"};
    private static final String[] STATUS_OPTIONS = {"Pending", "In Progress", "Completed", "Cancelled"};

    // One order in the order dropdown
    public static class OrderItem {
        private final int id;
        private final double total;
        private final String customerName;

        public OrderItem(int id, double total, String customerName) {
            this.id = id;
            this.total = total;
            this.customerName = customerName;
        }

        public int getId() { return id; }
        public double getTotal() { return total; }
        public String getCustomerName() { return customerName; }

        @Override
        public String toString() {
            return "Order #" + id + " - " + customerName + " (Total " + String.format("%.2f", total) + ")";
        }
    }

    // One row in the service requests table
    public static class ServiceRow {
        private final int id;
        private final int orderId;
        private final String customerName;
        private final String type;
        private final String status;
        private final String details;

        public ServiceRow(int id, int orderId, String customerName, String type, String status, String details) {
            this.id = id;
            this.orderId = orderId;
            this.customerName = customerName;
            this.type = type;
            this.status = status;
            this.details = details;
        }

        public int getId() { return id; }
        public int getOrderId() { return orderId; }
        public String getCustomerName() { return customerName; }
        public String getType() { return type; }
        public String getStatus() { return status; }
        public String getDetails() { return details; }
    }

    public static VBox build() {
        ObservableList<OrderItem> orders = FXCollections.observableArrayList();
        ObservableList<ServiceRow> services = FXCollections.observableArrayList();

        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("Service ID");
        txtId.setPrefWidth(100);

        ComboBox<OrderItem> cmbOrder = new ComboBox<>(orders);
        cmbOrder.setPromptText("Select order");
        cmbOrder.setPrefWidth(380);

        ComboBox<String> cmbType = new ComboBox<>(FXCollections.observableArrayList(TYPE_OPTIONS));
        cmbType.setValue("Alteration");
        cmbType.setPrefWidth(180);

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList(STATUS_OPTIONS));
        cmbStatus.setValue("Pending");
        cmbStatus.setPrefWidth(150);

        TextArea txtDetails = new TextArea();
        txtDetails.setPromptText("Details (e.g. waist 32 to 30, shorten sleeves)");
        txtDetails.setPrefRowCount(3);
        txtDetails.setPrefWidth(560);
        txtDetails.setWrapText(true);

        Button btnSave = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");

        TableView<ServiceRow> table = new TableView<>(services);
        table.setPrefHeight(300);

        TableColumn<ServiceRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<ServiceRow, Integer> colOrder = new TableColumn<>("Order");
        colOrder.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colOrder.setPrefWidth(80);

        TableColumn<ServiceRow, String> colCustomer = new TableColumn<>("Customer");
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colCustomer.setPrefWidth(180);

        TableColumn<ServiceRow, String> colType = new TableColumn<>("Service");
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colType.setPrefWidth(140);

        TableColumn<ServiceRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setPrefWidth(120);

        TableColumn<ServiceRow, String> colDetails = new TableColumn<>("Details");
        colDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
        colDetails.setPrefWidth(300);

        table.getColumns().add(colId);
        table.getColumns().add(colOrder);
        table.getColumns().add(colCustomer);
        table.getColumns().add(colType);
        table.getColumns().add(colStatus);
        table.getColumns().add(colDetails);

        loadOrders(orders);
        loadServices(services);

        Runnable reset = () -> {
            txtId.clear();
            cmbOrder.setValue(null);
            cmbType.setValue("Alteration");
            cmbStatus.setValue("Pending");
            txtDetails.clear();
            table.getSelectionModel().clearSelection();
        };

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            cmbOrder.setValue(findOrder(orders, sel.getOrderId()));
            cmbType.setValue(sel.getType());
            cmbStatus.setValue(sel.getStatus());
            txtDetails.setText(sel.getDetails());
        });

        btnSave.setOnAction(e -> {
            OrderItem o = cmbOrder.getValue();
            if (o == null) {
                showError("Select an order.");
                return;
            }
            if (cmbType.getValue() == null) {
                showError("Select a service type.");
                return;
            }
            String sql = "INSERT INTO service_requests (order_id, service_type, status, details) VALUES (?, ?, ?, ?)";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, o.getId());
                pst.setString(2, cmbType.getValue());
                pst.setString(3, cmbStatus.getValue());
                pst.setString(4, nullIfBlank(txtDetails.getText()));
                pst.executeUpdate();
                reset.run();
                loadServices(services);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a service request from the table first.");
                return;
            }
            OrderItem o = cmbOrder.getValue();
            if (o == null) {
                showError("Select an order.");
                return;
            }
            if (cmbType.getValue() == null) {
                showError("Select a service type.");
                return;
            }
            String sql = "UPDATE service_requests SET order_id = ?, service_type = ?, status = ?, details = ? "
                    + "WHERE service_id = ?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, o.getId());
                pst.setString(2, cmbType.getValue());
                pst.setString(3, cmbStatus.getValue());
                pst.setString(4, nullIfBlank(txtDetails.getText()));
                pst.setInt(5, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                reset.run();
                loadServices(services);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a service request from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this service request?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("DELETE FROM service_requests WHERE service_id = ?")) {
                pst.setInt(1, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                reset.run();
                loadServices(services);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        Label title = new Label("Service Request");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, txtId, cmbOrder);
        HBox row2 = new HBox(10, cmbType, cmbStatus);
        HBox row3 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear);
        VBox form = new VBox(8, row1, row2, txtDetails, row3);

        VBox root = new VBox(15, title, form, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static OrderItem findOrder(ObservableList<OrderItem> list, int id) {
        for (OrderItem o : list) {
            if (o.getId() == id) {
                return o;
            }
        }
        return null;
    }

    private static void loadOrders(ObservableList<OrderItem> list) {
        list.clear();
        String sql = "SELECT o.order_id, o.total, c.name AS customer_name "
                + "FROM orders o JOIN customers c ON o.customer_id = c.customer_id "
                + "ORDER BY o.order_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new OrderItem(
                        rs.getInt("order_id"),
                        rs.getDouble("total"),
                        rs.getString("customer_name")));
            }
        } catch (SQLException e) {
            showError("Order load error: " + e.getMessage());
        }
    }

    private static void loadServices(ObservableList<ServiceRow> list) {
        list.clear();
        String sql = "SELECT s.service_id, s.order_id, c.name AS customer_name, "
                + "s.service_type, s.status, s.details "
                + "FROM service_requests s "
                + "JOIN orders o ON s.order_id = o.order_id "
                + "JOIN customers c ON o.customer_id = c.customer_id "
                + "ORDER BY s.service_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new ServiceRow(
                        rs.getInt("service_id"),
                        rs.getInt("order_id"),
                        rs.getString("customer_name"),
                        rs.getString("service_type"),
                        rs.getString("status"),
                        nz(rs.getString("details"))));
            }
        } catch (SQLException e) {
            showError("Service load error: " + e.getMessage());
        }
    }

    private static String nullIfBlank(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}