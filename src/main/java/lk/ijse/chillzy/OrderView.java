package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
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
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class OrderView {

    private static final String[] STATUS_OPTIONS = {"Pending", "Completed", "Cancelled"};
    private static final String CANCELLED = "Cancelled";

    public static class OptionItem {
        private final int id;
        private final String name;
        private final double price;

        public OptionItem(int id, String name, double price) {
            this.id = id;
            this.name = name;
            this.price = price;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public double getPrice() { return price; }

        @Override
        public String toString() { return name; }
    }

    public static class LineItem {
        private final int productId;
        private final String productName;
        private final int quantity;
        private final double unitPrice;

        public LineItem(int productId, String productName, int quantity, double unitPrice) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getQuantity() { return quantity; }
        public double getUnitPrice() { return unitPrice; }
        public double getLineTotal() { return quantity * unitPrice; }
    }

    public static class OrderRow {
        private final int id;
        private final int customerId;
        private final int employeeId;
        private final String orderDate;
        private final String customerName;
        private final String employeeName;
        private final String status;
        private final double total;

        public OrderRow(int id, int customerId, int employeeId, String orderDate, String customerName,
                        String employeeName, String status, double total) {
            this.id = id;
            this.customerId = customerId;
            this.employeeId = employeeId;
            this.orderDate = orderDate;
            this.customerName = customerName;
            this.employeeName = employeeName;
            this.status = status;
            this.total = total;
        }

        public int getId() { return id; }
        public int getCustomerId() { return customerId; }
        public int getEmployeeId() { return employeeId; }
        public String getOrderDate() { return orderDate; }
        public String getCustomerName() { return customerName; }
        public String getEmployeeName() { return employeeName; }
        public String getStatus() { return status; }
        public double getTotal() { return total; }
    }

    public static VBox build() {
        ObservableList<OptionItem> customers = FXCollections.observableArrayList();
        ObservableList<OptionItem> employees = FXCollections.observableArrayList();
        ObservableList<OptionItem> products = FXCollections.observableArrayList();
        ObservableList<LineItem> cart = FXCollections.observableArrayList();
        ObservableList<LineItem> viewItems = FXCollections.observableArrayList();
        ObservableList<OrderRow> orders = FXCollections.observableArrayList();

        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("Order ID");
        txtId.setPrefWidth(90);

        ComboBox<OptionItem> cmbCustomer = new ComboBox<>(customers);
        cmbCustomer.setPromptText("Customer");
        cmbCustomer.setPrefWidth(220);

        ComboBox<OptionItem> cmbEmployee = new ComboBox<>(employees);
        cmbEmployee.setPromptText("Employee");
        cmbEmployee.setPrefWidth(200);

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList(STATUS_OPTIONS));
        cmbStatus.setValue("Pending");
        cmbStatus.setPrefWidth(150);

        ComboBox<OptionItem> cmbProduct = new ComboBox<>(products);
        cmbProduct.setPromptText("Product");
        cmbProduct.setPrefWidth(260);

        TextField txtQty = new TextField("1");
        txtQty.setPromptText("Qty");
        txtQty.setPrefWidth(80);

        Label lblTotal = new Label("Total: 0.00");
        lblTotal.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Button btnAdd = new Button("Add Item");
        Button btnRemove = new Button("Remove Item");
        Button btnSave = new Button("Save Order");
        Button btnUpdate = new Button("Update Order");
        Button btnDelete = new Button("Delete Order");
        Button btnClear = new Button("Clear");

        TableView<LineItem> tblCart = new TableView<>(cart);
        tblCart.setPrefHeight(200);
        addLineColumns(tblCart);

        TableView<LineItem> tblItems = new TableView<>(viewItems);
        tblItems.setPrefHeight(200);
        addLineColumns(tblItems);

        TableView<OrderRow> tblOrders = new TableView<>(orders);
        tblOrders.setPrefHeight(220);

        TableColumn<OrderRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<OrderRow, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("orderDate"));
        colDate.setPrefWidth(180);

        TableColumn<OrderRow, String> colCustomer = new TableColumn<>("Customer");
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colCustomer.setPrefWidth(180);

        TableColumn<OrderRow, String> colEmployee = new TableColumn<>("Employee");
        colEmployee.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        colEmployee.setPrefWidth(150);

        TableColumn<OrderRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setPrefWidth(110);

        TableColumn<OrderRow, Double> colTotal = new TableColumn<>("Total");
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colTotal.setPrefWidth(100);

        tblOrders.getColumns().add(colId);
        tblOrders.getColumns().add(colDate);
        tblOrders.getColumns().add(colCustomer);
        tblOrders.getColumns().add(colEmployee);
        tblOrders.getColumns().add(colStatus);
        tblOrders.getColumns().add(colTotal);

        loadCustomers(customers);
        loadEmployees(employees);
        loadProducts(products);
        loadOrders(orders);

        Runnable reset = () -> {
            txtId.clear();
            cmbCustomer.setValue(null);
            cmbEmployee.setValue(null);
            cmbStatus.setValue("Pending");
            cmbProduct.setValue(null);
            txtQty.setText("1");
            cart.clear();
            viewItems.clear();
            lblTotal.setText("Total: 0.00");
            tblOrders.getSelectionModel().clearSelection();
        };

        tblOrders.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            cmbCustomer.setValue(findById(customers, sel.getCustomerId()));
            cmbEmployee.setValue(findById(employees, sel.getEmployeeId()));
            cmbStatus.setValue(sel.getStatus());
            try {
                List<LineItem> saved = loadItems(sel.getId());
                viewItems.setAll(saved);
                cart.setAll(saved);
            } catch (SQLException ex) {
                showError("Load items error: " + ex.getMessage());
            }
            refreshTotal(cart, lblTotal);
        });

        btnAdd.setOnAction(e -> {
            OptionItem p = cmbProduct.getValue();
            if (p == null) {
                showError("Select a product.");
                return;
            }
            int qty;
            try {
                qty = Integer.parseInt(txtQty.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Quantity must be a whole number.");
                return;
            }
            if (qty <= 0) {
                showError("Quantity must be at least 1.");
                return;
            }
            for (int i = 0; i < cart.size(); i++) {
                LineItem li = cart.get(i);
                if (li.getProductId() == p.getId()) {
                    cart.set(i, new LineItem(p.getId(), p.getName(), li.getQuantity() + qty, p.getPrice()));
                    refreshTotal(cart, lblTotal);
                    return;
                }
            }
            cart.add(new LineItem(p.getId(), p.getName(), qty, p.getPrice()));
            refreshTotal(cart, lblTotal);
        });

        btnRemove.setOnAction(e -> {
            LineItem sel = tblCart.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showError("Select an item in the order items table to remove.");
                return;
            }
            cart.remove(sel);
            refreshTotal(cart, lblTotal);
        });

        btnSave.setOnAction(e -> {
            OptionItem c = cmbCustomer.getValue();
            OptionItem emp = cmbEmployee.getValue();
            if (c == null) {
                showError("Select a customer.");
                return;
            }
            if (emp == null) {
                showError("Select an employee.");
                return;
            }
            if (cart.isEmpty()) {
                showError("Add at least one product to the order.");
                return;
            }
            try {
                int newId = saveOrder(c.getId(), emp.getId(), cmbStatus.getValue(),
                        new ArrayList<>(cart), total(cart));
                showInfo("Order #" + newId + " saved.");
                reset.run();
                loadOrders(orders);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an order from the table first.");
                return;
            }
            OptionItem c = cmbCustomer.getValue();
            OptionItem emp = cmbEmployee.getValue();
            if (c == null) {
                showError("Select a customer.");
                return;
            }
            if (emp == null) {
                showError("Select an employee.");
                return;
            }
            if (cart.isEmpty()) {
                showError("An order must have at least one item.");
                return;
            }
            try {
                updateOrder(Integer.parseInt(txtId.getText()), c.getId(), emp.getId(),
                        cmbStatus.getValue(), new ArrayList<>(cart), total(cart));
                showInfo("Order #" + txtId.getText() + " updated.");
                reset.run();
                loadOrders(orders);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an order from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this order and its items?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                deleteOrder(Integer.parseInt(txtId.getText()));
                reset.run();
                loadOrders(orders);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        Label title = new Label("Order");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, new Label("Order:"), txtId, cmbCustomer, cmbEmployee, cmbStatus);
        HBox row2 = new HBox(10, cmbProduct, txtQty, btnAdd, btnRemove);
        HBox row3 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear, lblTotal);

        VBox cartBox = new VBox(6, new Label("Order items (editable):"), tblCart);
        VBox itemsBox = new VBox(6, new Label("Saved items (before edit):"), tblItems);
        HBox.setHgrow(cartBox, Priority.ALWAYS);
        HBox.setHgrow(itemsBox, Priority.ALWAYS);
        HBox tables = new HBox(15, cartBox, itemsBox);

        VBox root = new VBox(10, title, row1, row2, row3, tables, new Label("Orders:"), tblOrders);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void addLineColumns(TableView<LineItem> table) {
        TableColumn<LineItem, String> colProduct = new TableColumn<>("Product");
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colProduct.setPrefWidth(200);

        TableColumn<LineItem, Integer> colQty = new TableColumn<>("Qty");
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colQty.setPrefWidth(70);

        TableColumn<LineItem, Double> colUnit = new TableColumn<>("Unit Price");
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colUnit.setPrefWidth(100);

        TableColumn<LineItem, Double> colLine = new TableColumn<>("Line Total");
        colLine.setCellValueFactory(new PropertyValueFactory<>("lineTotal"));
        colLine.setPrefWidth(100);

        table.getColumns().add(colProduct);
        table.getColumns().add(colQty);
        table.getColumns().add(colUnit);
        table.getColumns().add(colLine);
    }

    private static double total(List<LineItem> items) {
        double sum = 0;
        for (LineItem li : items) {
            sum += li.getLineTotal();
        }
        return sum;
    }

    private static void refreshTotal(List<LineItem> items, Label lbl) {
        lbl.setText(String.format("Total: %.2f", total(items)));
    }

    private static OptionItem findById(List<OptionItem> list, int id) {
        for (OptionItem o : list) {
            if (o.getId() == id) {
                return o;
            }
        }
        return null;
    }

    private static void loadCustomers(ObservableList<OptionItem> list) {
        list.clear();
        String sql = "SELECT customer_id, name FROM customers ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new OptionItem(rs.getInt("customer_id"), rs.getString("name"), 0));
            }
        } catch (SQLException e) {
            showError("Customer load error: " + e.getMessage());
        }
    }

    private static void loadEmployees(ObservableList<OptionItem> list) {
        list.clear();
        String sql = "SELECT employee_id, name FROM employees WHERE status = 'Active' ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new OptionItem(rs.getInt("employee_id"), rs.getString("name"), 0));
            }
        } catch (SQLException e) {
            showError("Employee load error: " + e.getMessage());
        }
    }

    private static void loadProducts(ObservableList<OptionItem> list) {
        list.clear();
        String sql = "SELECT product_id, name, price FROM products ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new OptionItem(rs.getInt("product_id"), rs.getString("name"), rs.getDouble("price")));
            }
        } catch (SQLException e) {
            showError("Product load error: " + e.getMessage());
        }
    }

    private static void loadOrders(ObservableList<OrderRow> list) {
        list.clear();
        String sql = "SELECT o.order_id, o.customer_id, o.employee_id, o.order_date, "
                + "c.name AS customer_name, e.name AS employee_name, o.status, o.total "
                + "FROM orders o "
                + "JOIN customers c ON o.customer_id = c.customer_id "
                + "JOIN employees e ON o.employee_id = e.employee_id "
                + "ORDER BY o.order_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("order_date");
                list.add(new OrderRow(
                        rs.getInt("order_id"),
                        rs.getInt("customer_id"),
                        rs.getInt("employee_id"),
                        ts == null ? "" : ts.toString(),
                        rs.getString("customer_name"),
                        rs.getString("employee_name"),
                        rs.getString("status"),
                        rs.getDouble("total")));
            }
        } catch (SQLException e) {
            showError("Order load error: " + e.getMessage());
        }
    }

    private static List<LineItem> loadItems(int orderId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return loadItemsTx(con, orderId);
        }
    }

    private static List<LineItem> loadItemsTx(Connection con, int orderId) throws SQLException {
        List<LineItem> items = new ArrayList<>();
        String sql = "SELECT oi.product_id, p.name, oi.quantity, oi.unit_price "
                + "FROM order_items oi JOIN products p ON oi.product_id = p.product_id "
                + "WHERE oi.order_id = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    items.add(new LineItem(
                            rs.getInt("product_id"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("unit_price")));
                }
            }
        }
        return items;
    }

    // Save: stock is reduced only when the order is not Cancelled
    private static int saveOrder(int customerId, int employeeId, String status,
                                 List<LineItem> items, double total) throws SQLException {
        boolean active = !CANCELLED.equals(status);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (active) {
                    checkStock(con, items);
                }

                int orderId;
                try (PreparedStatement pst = con.prepareStatement(
                        "INSERT INTO orders (customer_id, employee_id, status, total) VALUES (?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, customerId);
                    pst.setInt(2, employeeId);
                    pst.setString(3, status);
                    pst.setDouble(4, total);
                    pst.executeUpdate();
                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        keys.next();
                        orderId = keys.getInt(1);
                    }
                }

                insertItems(con, orderId, items);

                if (active) {
                    for (LineItem li : items) {
                        adjustStock(con, li.getProductId(), -li.getQuantity());
                    }
                }

                con.commit();
                return orderId;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Update: restores old stock if the old order was active,
    // checks and reduces stock if the new status is active,
    // and blocks cancelling an order that already has payments
    private static void updateOrder(int orderId, int customerId, int employeeId, String newStatus,
                                    List<LineItem> newItems, double total) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String oldStatus = getOrderStatus(con, orderId);
                boolean oldActive = !CANCELLED.equals(oldStatus);
                boolean newActive = !CANCELLED.equals(newStatus);

                if (!newActive && getPaidAmount(con, orderId) > 0) {
                    throw new SQLException("This order has payments. Delete its payments before cancelling it.");
                }

                if (oldActive) {
                    for (LineItem li : loadItemsTx(con, orderId)) {
                        if (getStock(con, li.getProductId()) >= 0) {
                            adjustStock(con, li.getProductId(), li.getQuantity());
                        }
                    }
                }

                if (newActive) {
                    checkStock(con, newItems);
                }

                try (PreparedStatement pst = con.prepareStatement("DELETE FROM order_items WHERE order_id = ?")) {
                    pst.setInt(1, orderId);
                    pst.executeUpdate();
                }
                insertItems(con, orderId, newItems);

                if (newActive) {
                    for (LineItem li : newItems) {
                        adjustStock(con, li.getProductId(), -li.getQuantity());
                    }
                }

                try (PreparedStatement pst = con.prepareStatement(
                        "UPDATE orders SET customer_id = ?, employee_id = ?, status = ?, total = ? WHERE order_id = ?")) {
                    pst.setInt(1, customerId);
                    pst.setInt(2, employeeId);
                    pst.setString(3, newStatus);
                    pst.setDouble(4, total);
                    pst.setInt(5, orderId);
                    pst.executeUpdate();
                }

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Delete: blocked if payments exist, restores stock only if the order was active
    private static void deleteOrder(int orderId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (getPaidAmount(con, orderId) > 0) {
                    throw new SQLException("This order has payments. Delete its payments first.");
                }

                String status = getOrderStatus(con, orderId);
                if (!CANCELLED.equals(status)) {
                    for (LineItem li : loadItemsTx(con, orderId)) {
                        if (getStock(con, li.getProductId()) >= 0) {
                            adjustStock(con, li.getProductId(), li.getQuantity());
                        }
                    }
                }

                try (PreparedStatement delItems = con.prepareStatement("DELETE FROM order_items WHERE order_id = ?");
                     PreparedStatement delOrder = con.prepareStatement("DELETE FROM orders WHERE order_id = ?")) {
                    delItems.setInt(1, orderId);
                    delItems.executeUpdate();
                    delOrder.setInt(1, orderId);
                    delOrder.executeUpdate();
                }

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private static void insertItems(Connection con, int orderId, List<LineItem> items) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)")) {
            for (LineItem li : items) {
                pst.setInt(1, orderId);
                pst.setInt(2, li.getProductId());
                pst.setInt(3, li.getQuantity());
                pst.setDouble(4, li.getUnitPrice());
                pst.addBatch();
            }
            pst.executeBatch();
        }
    }

    // Throws an error if any item has no inventory record or not enough stock
    private static void checkStock(Connection con, List<LineItem> items) throws SQLException {
        for (LineItem li : items) {
            int available = getStock(con, li.getProductId());
            if (available < 0) {
                throw new SQLException("No inventory record for product: " + li.getProductName());
            }
            if (available < li.getQuantity()) {
                throw new SQLException("Not enough stock for " + li.getProductName()
                        + " (available: " + available + ", requested: " + li.getQuantity() + ")");
            }
        }
    }

    private static String getOrderStatus(Connection con, int orderId) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement("SELECT status FROM orders WHERE order_id = ?")) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        }
    }

    private static double getPaidAmount(Connection con, int orderId) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE order_id = ?")) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    // Returns quantity in stock, or -1 if no inventory record exists
    private static int getStock(Connection con, int productId) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "SELECT quantity FROM inventory WHERE product_id = ?")) {
            pst.setInt(1, productId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    // Adds delta to inventory quantity (negative delta reduces stock)
    private static void adjustStock(Connection con, int productId, int delta) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ?")) {
            pst.setInt(1, delta);
            pst.setInt(2, productId);
            pst.executeUpdate();
        }
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private static void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}