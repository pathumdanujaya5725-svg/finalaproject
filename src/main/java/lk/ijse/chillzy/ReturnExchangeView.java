package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ReturnExchangeView {

    private static final String[] TYPE_OPTIONS = {"Return", "Exchange"};
    private static final String[] STATUS_OPTIONS = {"Pending", "Completed", "Rejected"};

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

    // A product that was bought in the selected order (with how many were bought)
    public static class ProductLine {
        private final int productId;
        private final String productName;
        private final int boughtQty;

        public ProductLine(int productId, String productName, int boughtQty) {
            this.productId = productId;
            this.productName = productName;
            this.boughtQty = boughtQty;
        }

        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getBoughtQty() { return boughtQty; }

        @Override
        public String toString() {
            return productName + " (bought: " + boughtQty + ")";
        }
    }

    // A line in the return: product plus the quantity being returned
    public static class ReturnLine {
        private final int productId;
        private final String productName;
        private final int quantity;

        public ReturnLine(int productId, String productName, int quantity) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
        }

        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getQuantity() { return quantity; }
    }

    public static class ReturnRow {
        private final int id;
        private final int orderId;
        private final String customerName;
        private final String type;
        private final String reason;
        private final String status;

        public ReturnRow(int id, int orderId, String customerName, String type, String reason, String status) {
            this.id = id;
            this.orderId = orderId;
            this.customerName = customerName;
            this.type = type;
            this.reason = reason;
            this.status = status;
        }

        public int getId() { return id; }
        public int getOrderId() { return orderId; }
        public String getCustomerName() { return customerName; }
        public String getType() { return type; }
        public String getReason() { return reason; }
        public String getStatus() { return status; }
    }

    public static VBox build() {
        ObservableList<OrderItem> orders = FXCollections.observableArrayList();
        ObservableList<ProductLine> orderProducts = FXCollections.observableArrayList();
        ObservableList<ReturnLine> cart = FXCollections.observableArrayList();
        ObservableList<ReturnLine> savedLines = FXCollections.observableArrayList();
        ObservableList<ReturnRow> returns = FXCollections.observableArrayList();

        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("Return ID");
        txtId.setPrefWidth(100);

        ComboBox<OrderItem> cmbOrder = new ComboBox<>(orders);
        cmbOrder.setPromptText("Select order");
        cmbOrder.setPrefWidth(380);

        ComboBox<String> cmbType = new ComboBox<>(FXCollections.observableArrayList(TYPE_OPTIONS));
        cmbType.setValue("Return");
        cmbType.setPrefWidth(140);

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList(STATUS_OPTIONS));
        cmbStatus.setValue("Pending");
        cmbStatus.setPrefWidth(150);

        ComboBox<ProductLine> cmbProduct = new ComboBox<>(orderProducts);
        cmbProduct.setPromptText("Product from this order");
        cmbProduct.setPrefWidth(300);

        TextField txtQty = new TextField("1");
        txtQty.setPromptText("Qty");
        txtQty.setPrefWidth(80);

        TextArea txtReason = new TextArea();
        txtReason.setPromptText("Reason (e.g. wrong size, damaged)");
        txtReason.setPrefRowCount(2);
        txtReason.setPrefWidth(560);
        txtReason.setWrapText(true);

        Button btnAdd = new Button("Add Item");
        Button btnRemove = new Button("Remove Item");
        Button btnSave = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");

        Label lblInfo = new Label("Select an order, then add the products and quantities being returned.");

        // New return items (editable before saving)
        TableView<ReturnLine> tblCart = new TableView<>(cart);
        tblCart.setPrefHeight(180);
        addLineColumns(tblCart);

        // Saved return items of the selected record (view only)
        TableView<ReturnLine> tblSaved = new TableView<>(savedLines);
        tblSaved.setPrefHeight(180);
        addLineColumns(tblSaved);

        TableView<ReturnRow> table = new TableView<>(returns);
        table.setPrefHeight(220);

        TableColumn<ReturnRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<ReturnRow, Integer> colOrder = new TableColumn<>("Order");
        colOrder.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colOrder.setPrefWidth(80);

        TableColumn<ReturnRow, String> colCustomer = new TableColumn<>("Customer");
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colCustomer.setPrefWidth(180);

        TableColumn<ReturnRow, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colType.setPrefWidth(110);

        TableColumn<ReturnRow, String> colReason = new TableColumn<>("Reason");
        colReason.setCellValueFactory(new PropertyValueFactory<>("reason"));
        colReason.setPrefWidth(300);

        TableColumn<ReturnRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setPrefWidth(120);

        table.getColumns().add(colId);
        table.getColumns().add(colOrder);
        table.getColumns().add(colCustomer);
        table.getColumns().add(colType);
        table.getColumns().add(colReason);
        table.getColumns().add(colStatus);

        loadOrders(orders);
        loadReturns(returns);

        Runnable reset = () -> {
            txtId.clear();
            cmbOrder.setValue(null);
            cmbType.setValue("Return");
            cmbStatus.setValue("Pending");
            cmbProduct.setValue(null);
            txtQty.setText("1");
            txtReason.clear();
            cart.clear();
            savedLines.clear();
            orderProducts.clear();
            lblInfo.setText("Select an order, then add the products and quantities being returned.");
            table.getSelectionModel().clearSelection();
        };

        // When the order changes, load the products bought in it
        cmbOrder.valueProperty().addListener((obs, oldV, sel) -> {
            orderProducts.clear();
            cart.clear();
            if (sel != null) {
                try {
                    orderProducts.setAll(loadOrderProducts(sel.getId()));
                } catch (SQLException ex) {
                    showError("Product load error: " + ex.getMessage());
                }
            }
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            cmbOrder.setValue(findOrder(orders, sel.getOrderId()));
            cmbType.setValue(sel.getType());
            cmbStatus.setValue(sel.getStatus());
            txtReason.setText(sel.getReason());
            cart.clear();
            try {
                savedLines.setAll(loadReturnLines(sel.getId()));
            } catch (SQLException ex) {
                showError("Load items error: " + ex.getMessage());
            }
        });

        btnAdd.setOnAction(e -> {
            ProductLine p = cmbProduct.getValue();
            if (p == null) {
                showError("Select a product from the order.");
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
            // Cannot return more than was bought (counting what is already in this return)
            int alreadyInCart = 0;
            for (ReturnLine rl : cart) {
                if (rl.getProductId() == p.getProductId()) {
                    alreadyInCart = rl.getQuantity();
                }
            }
            if (qty + alreadyInCart > p.getBoughtQty()) {
                showError("Cannot return more than bought. Bought: " + p.getBoughtQty()
                        + ", already in this return: " + alreadyInCart);
                return;
            }
            for (int i = 0; i < cart.size(); i++) {
                ReturnLine rl = cart.get(i);
                if (rl.getProductId() == p.getProductId()) {
                    cart.set(i, new ReturnLine(p.getProductId(), p.getProductName(), rl.getQuantity() + qty));
                    return;
                }
            }
            cart.add(new ReturnLine(p.getProductId(), p.getProductName(), qty));
        });

        btnRemove.setOnAction(e -> {
            ReturnLine sel = tblCart.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showError("Select an item in the return items table to remove.");
                return;
            }
            cart.remove(sel);
        });

        btnSave.setOnAction(e -> {
            OrderItem o = cmbOrder.getValue();
            if (o == null) {
                showError("Select an order.");
                return;
            }
            if (cart.isEmpty()) {
                showError("Add at least one product to the return.");
                return;
            }
            try {
                int newId = saveReturn(o.getId(), cmbType.getValue(), blankToNull(txtReason.getText()),
                        cmbStatus.getValue(), new ArrayList<>(cart));
                showInfo("Return/Exchange #" + newId + " saved.");
                reset.run();
                loadReturns(returns);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a return/exchange from the table first.");
                return;
            }
            OrderItem o = cmbOrder.getValue();
            if (o == null) {
                showError("Select an order.");
                return;
            }
            if (cart.isEmpty()) {
                showError("Add at least one product to the return.");
                return;
            }
            try {
                updateReturn(Integer.parseInt(txtId.getText()), o.getId(), cmbType.getValue(),
                        blankToNull(txtReason.getText()), cmbStatus.getValue(), new ArrayList<>(cart));
                showInfo("Return/Exchange updated.");
                reset.run();
                loadReturns(returns);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a return/exchange from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this record?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                deleteReturn(Integer.parseInt(txtId.getText()));
                showInfo("Record deleted.");
                reset.run();
                loadReturns(returns);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        Label title = new Label("Return / Exchange");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, txtId, cmbOrder, cmbType, cmbStatus);
        HBox row2 = new HBox(10, cmbProduct, txtQty, btnAdd, btnRemove);
        HBox row3 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear);
        VBox form = new VBox(8, row1, row2, txtReason, row3, lblInfo);

        HBox tables = new HBox(15,
                new VBox(6, new Label("Return items (new):"), tblCart),
                new VBox(6, new Label("Saved return items (view only):"), tblSaved));
        HBox.setHgrow(tables.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(tables.getChildren().get(1), Priority.ALWAYS);

        VBox root = new VBox(10, title, form, tables, new Label("Returns / Exchanges:"), table);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void addLineColumns(TableView<ReturnLine> table) {
        TableColumn<ReturnLine, String> colProduct = new TableColumn<>("Product");
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colProduct.setPrefWidth(260);

        TableColumn<ReturnLine, Integer> colQty = new TableColumn<>("Qty");
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colQty.setPrefWidth(90);

        table.getColumns().add(colProduct);
        table.getColumns().add(colQty);
    }

    // Saves the return header and its items; stock is added back only if status is Completed
    private static int saveReturn(int orderId, String type, String reason, String status,
                                  List<ReturnLine> lines) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int returnId;
                try (PreparedStatement pst = con.prepareStatement(
                        "INSERT INTO return_exchanges (order_id, type, reason, status) VALUES (?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, orderId);
                    pst.setString(2, type);
                    pst.setString(3, reason);
                    pst.setString(4, status);
                    pst.executeUpdate();
                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        keys.next();
                        returnId = keys.getInt(1);
                    }
                }

                insertLines(con, returnId, lines);

                if ("Completed".equals(status)) {
                    adjustStock(con, lines, +1);
                }

                con.commit();
                return returnId;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Replaces items; stock is reversed for the old Completed state and applied for the new one
    private static void updateReturn(int returnId, int orderId, String type, String reason, String status,
                                     List<ReturnLine> lines) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String oldStatus = getStatus(con, returnId);
                if ("Completed".equals(oldStatus)) {
                    adjustStock(con, loadLinesTx(con, returnId), -1);
                }

                try (PreparedStatement pst = con.prepareStatement("DELETE FROM return_items WHERE return_id = ?")) {
                    pst.setInt(1, returnId);
                    pst.executeUpdate();
                }

                try (PreparedStatement pst = con.prepareStatement(
                        "UPDATE return_exchanges SET order_id = ?, type = ?, reason = ?, status = ? WHERE return_id = ?")) {
                    pst.setInt(1, orderId);
                    pst.setString(2, type);
                    pst.setString(3, reason);
                    pst.setString(4, status);
                    pst.setInt(5, returnId);
                    pst.executeUpdate();
                }

                insertLines(con, returnId, lines);

                if ("Completed".equals(status)) {
                    adjustStock(con, lines, +1);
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

    // Deletes the record; if it was Completed, the returned stock is taken back out
    private static void deleteReturn(int returnId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String status = getStatus(con, returnId);
                if ("Completed".equals(status)) {
                    adjustStock(con, loadLinesTx(con, returnId), -1);
                }
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM return_items WHERE return_id = ?")) {
                    pst.setInt(1, returnId);
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM return_exchanges WHERE return_id = ?")) {
                    pst.setInt(1, returnId);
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

    // sign = +1 adds stock back, sign = -1 takes it out
    private static void adjustStock(Connection con, List<ReturnLine> lines, int sign) throws SQLException {
        for (ReturnLine rl : lines) {
            try (PreparedStatement pst = con.prepareStatement(
                    "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ?")) {
                pst.setInt(1, sign * rl.getQuantity());
                pst.setInt(2, rl.getProductId());
                pst.executeUpdate();
            }
        }
    }

    private static void insertLines(Connection con, int returnId, List<ReturnLine> lines) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO return_items (return_id, product_id, quantity) VALUES (?, ?, ?)")) {
            for (ReturnLine rl : lines) {
                pst.setInt(1, returnId);
                pst.setInt(2, rl.getProductId());
                pst.setInt(3, rl.getQuantity());
                pst.addBatch();
            }
            pst.executeBatch();
        }
    }

    // Products bought in the order, with the total bought quantity for each
    private static List<ProductLine> loadOrderProducts(int orderId) throws SQLException {
        List<ProductLine> list = new ArrayList<>();
        String sql = "SELECT oi.product_id, p.name, SUM(oi.quantity) AS bought "
                + "FROM order_items oi JOIN products p ON oi.product_id = p.product_id "
                + "WHERE oi.order_id = ? GROUP BY oi.product_id, p.name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductLine(rs.getInt("product_id"), rs.getString("name"), rs.getInt("bought")));
                }
            }
        }
        return list;
    }

    private static List<ReturnLine> loadReturnLines(int returnId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return loadLinesTx(con, returnId);
        }
    }

    private static List<ReturnLine> loadLinesTx(Connection con, int returnId) throws SQLException {
        List<ReturnLine> list = new ArrayList<>();
        String sql = "SELECT ri.product_id, p.name, ri.quantity "
                + "FROM return_items ri JOIN products p ON ri.product_id = p.product_id "
                + "WHERE ri.return_id = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, returnId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(new ReturnLine(rs.getInt("product_id"), rs.getString("name"), rs.getInt("quantity")));
                }
            }
        }
        return list;
    }

    private static String getStatus(Connection con, int returnId) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement("SELECT status FROM return_exchanges WHERE return_id = ?")) {
            pst.setInt(1, returnId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        }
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

    private static void loadReturns(ObservableList<ReturnRow> list) {
        list.clear();
        String sql = "SELECT r.return_id, r.order_id, c.name AS customer_name, r.type, r.reason, r.status "
                + "FROM return_exchanges r "
                + "JOIN orders o ON r.order_id = o.order_id "
                + "JOIN customers c ON o.customer_id = c.customer_id "
                + "ORDER BY r.return_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new ReturnRow(
                        rs.getInt("return_id"),
                        rs.getInt("order_id"),
                        rs.getString("customer_name"),
                        rs.getString("type"),
                        nz(rs.getString("reason")),
                        rs.getString("status")));
            }
        } catch (SQLException e) {
            showError("Return load error: " + e.getMessage());
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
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