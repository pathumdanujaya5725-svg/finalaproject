package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class SupplierDeliveryView {

    public static class SupplierItem {
        private final int id;
        private final String name;

        public SupplierItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() { return id; }

        @Override
        public String toString() { return name; }
    }

    public static class ProductItem {
        private final int id;
        private final String name;

        public ProductItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() { return id; }

        @Override
        public String toString() { return name; }
    }

    // One product line inside a delivery
    public static class ItemLine {
        private final int productId;
        private final String productName;
        private final int quantity;
        private final double unitCost;

        public ItemLine(int productId, String productName, int quantity, double unitCost) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitCost = unitCost;
        }

        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getQuantity() { return quantity; }
        public double getUnitCost() { return unitCost; }
        public double getLineTotal() { return quantity * unitCost; }
    }

    // One row in the deliveries table
    public static class DeliveryRow {
        private final int id;
        private final int supplierId;
        private final LocalDate date;
        private final String supplierName;
        private final String details;
        private final double total;

        public DeliveryRow(int id, int supplierId, LocalDate date, String supplierName,
                           String details, double total) {
            this.id = id;
            this.supplierId = supplierId;
            this.date = date;
            this.supplierName = supplierName;
            this.details = details;
            this.total = total;
        }

        public int getId() { return id; }
        public int getSupplierId() { return supplierId; }
        public LocalDate getDate() { return date; }
        public String getSupplierName() { return supplierName; }
        public String getDetails() { return details; }
        public double getTotal() { return total; }
    }

    public static VBox build() {
        ObservableList<SupplierItem> suppliers = FXCollections.observableArrayList();
        ObservableList<ProductItem> products = FXCollections.observableArrayList();
        ObservableList<ItemLine> cart = FXCollections.observableArrayList();
        ObservableList<ItemLine> viewItems = FXCollections.observableArrayList();
        ObservableList<DeliveryRow> deliveries = FXCollections.observableArrayList();

        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("Delivery ID");
        txtId.setPrefWidth(100);

        ComboBox<SupplierItem> cmbSupplier = new ComboBox<>(suppliers);
        cmbSupplier.setPromptText("Supplier");
        cmbSupplier.setPrefWidth(260);

        DatePicker dpDate = new DatePicker(LocalDate.now());
        dpDate.setPrefWidth(160);

        TextField txtDetails = new TextField();
        txtDetails.setPromptText("Details / invoice no.");
        txtDetails.setPrefWidth(260);

        ComboBox<ProductItem> cmbProduct = new ComboBox<>(products);
        cmbProduct.setPromptText("Product");
        cmbProduct.setPrefWidth(260);

        TextField txtQty = new TextField("1");
        txtQty.setPromptText("Qty");
        txtQty.setPrefWidth(80);

        TextField txtCost = new TextField();
        txtCost.setPromptText("Unit cost");
        txtCost.setPrefWidth(120);

        Button btnAdd = new Button("Add Item");
        Button btnRemove = new Button("Remove Item");
        Button btnSave = new Button("Save Delivery");
        Button btnDelete = new Button("Delete Delivery");
        Button btnClear = new Button("Clear");

        Label lblTotal = new Label("Total: 0.00");
        lblTotal.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        TableView<ItemLine> tblCart = new TableView<>(cart);
        tblCart.setPrefHeight(180);
        addItemColumns(tblCart);

        TableView<ItemLine> tblItems = new TableView<>(viewItems);
        tblItems.setPrefHeight(180);
        addItemColumns(tblItems);

        TableView<DeliveryRow> tblDeliveries = new TableView<>(deliveries);
        tblDeliveries.setPrefHeight(220);

        TableColumn<DeliveryRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<DeliveryRow, LocalDate> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colDate.setPrefWidth(120);

        TableColumn<DeliveryRow, String> colSupplier = new TableColumn<>("Supplier");
        colSupplier.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        colSupplier.setPrefWidth(220);

        TableColumn<DeliveryRow, String> colDetails = new TableColumn<>("Details");
        colDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
        colDetails.setPrefWidth(260);

        TableColumn<DeliveryRow, Double> colTotal = new TableColumn<>("Total Cost");
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colTotal.setPrefWidth(120);

        tblDeliveries.getColumns().add(colId);
        tblDeliveries.getColumns().add(colDate);
        tblDeliveries.getColumns().add(colSupplier);
        tblDeliveries.getColumns().add(colDetails);
        tblDeliveries.getColumns().add(colTotal);

        loadSuppliers(suppliers);
        loadProducts(products);
        loadDeliveries(deliveries);

        Runnable reset = () -> {
            txtId.clear();
            cmbSupplier.setValue(null);
            dpDate.setValue(LocalDate.now());
            txtDetails.clear();
            cmbProduct.setValue(null);
            txtQty.setText("1");
            txtCost.clear();
            cart.clear();
            viewItems.clear();
            lblTotal.setText("Total: 0.00");
            tblDeliveries.getSelectionModel().clearSelection();
        };

        // Selecting a saved delivery shows its items (view only)
        tblDeliveries.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            cmbSupplier.setValue(findSupplier(suppliers, sel.getSupplierId()));
            dpDate.setValue(sel.getDate());
            txtDetails.setText(sel.getDetails());
            cart.clear();
            try {
                viewItems.setAll(loadItems(sel.getId()));
            } catch (SQLException ex) {
                showError("Load items error: " + ex.getMessage());
            }
            lblTotal.setText(String.format("Total: %.2f", sel.getTotal()));
        });

        btnAdd.setOnAction(e -> {
            ProductItem p = cmbProduct.getValue();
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
            double cost;
            try {
                cost = Double.parseDouble(txtCost.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Unit cost must be a number.");
                return;
            }
            if (cost < 0) {
                showError("Unit cost cannot be negative.");
                return;
            }
            // Same product added twice: merge the quantity
            for (int i = 0; i < cart.size(); i++) {
                ItemLine li = cart.get(i);
                if (li.getProductId() == p.getId()) {
                    cart.set(i, new ItemLine(p.getId(), p.toString(), li.getQuantity() + qty, cost));
                    refreshTotal(cart, lblTotal);
                    return;
                }
            }
            cart.add(new ItemLine(p.getId(), p.toString(), qty, cost));
            refreshTotal(cart, lblTotal);
        });

        btnRemove.setOnAction(e -> {
            ItemLine sel = tblCart.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showError("Select an item in the delivery items table to remove.");
                return;
            }
            cart.remove(sel);
            refreshTotal(cart, lblTotal);
        });

        btnSave.setOnAction(e -> {
            if (!txtId.getText().isEmpty()) {
                showError("This delivery is already saved. To correct it, delete it and enter it again.");
                return;
            }
            SupplierItem s = cmbSupplier.getValue();
            if (s == null) {
                showError("Select a supplier.");
                return;
            }
            if (dpDate.getValue() == null) {
                showError("Select a delivery date.");
                return;
            }
            if (cart.isEmpty()) {
                showError("Add at least one item to the delivery.");
                return;
            }
            try {
                int newId = saveDelivery(s.getId(), dpDate.getValue(), blankToNull(txtDetails.getText()),
                        new ArrayList<>(cart));
                showInfo("Delivery #" + newId + " saved. Stock has been updated.");
                reset.run();
                loadDeliveries(deliveries);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a delivery from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this delivery and reduce its stock?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                deleteDelivery(Integer.parseInt(txtId.getText()));
                showInfo("Delivery deleted. Stock has been reduced.");
                reset.run();
                loadDeliveries(deliveries);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        Label title = new Label("Supplier Delivery");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, txtId, cmbSupplier, dpDate, txtDetails);
        HBox row2 = new HBox(10, cmbProduct, txtQty, txtCost, btnAdd, btnRemove);
        HBox row3 = new HBox(10, btnSave, btnDelete, btnClear, lblTotal);

        VBox cartBox = new VBox(6, new Label("Delivery items (new):"), tblCart);
        VBox itemsBox = new VBox(6, new Label("Saved items (view only):"), tblItems);
        HBox.setHgrow(cartBox, Priority.ALWAYS);
        HBox.setHgrow(itemsBox, Priority.ALWAYS);
        HBox tables = new HBox(15, cartBox, itemsBox);

        VBox root = new VBox(10, title, row1, row2, row3, tables, new Label("Deliveries:"), tblDeliveries);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void addItemColumns(TableView<ItemLine> table) {
        TableColumn<ItemLine, String> colProduct = new TableColumn<>("Product");
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colProduct.setPrefWidth(220);

        TableColumn<ItemLine, Integer> colQty = new TableColumn<>("Qty");
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colQty.setPrefWidth(70);

        TableColumn<ItemLine, Double> colCost = new TableColumn<>("Unit Cost");
        colCost.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colCost.setPrefWidth(100);

        TableColumn<ItemLine, Double> colLine = new TableColumn<>("Line Total");
        colLine.setCellValueFactory(new PropertyValueFactory<>("lineTotal"));
        colLine.setPrefWidth(110);

        table.getColumns().add(colProduct);
        table.getColumns().add(colQty);
        table.getColumns().add(colCost);
        table.getColumns().add(colLine);
    }

    private static double total(List<ItemLine> items) {
        double sum = 0;
        for (ItemLine li : items) {
            sum += li.getLineTotal();
        }
        return sum;
    }

    private static void refreshTotal(List<ItemLine> items, Label lbl) {
        lbl.setText(String.format("Total: %.2f", total(items)));
    }

    private static SupplierItem findSupplier(List<SupplierItem> list, int id) {
        for (SupplierItem s : list) {
            if (s.getId() == id) {
                return s;
            }
        }
        return null;
    }

    // Saves the delivery header, its items, and increases stock, all in one transaction
    private static int saveDelivery(int supplierId, LocalDate date, String details, List<ItemLine> items)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int deliveryId;
                try (PreparedStatement pst = con.prepareStatement(
                        "INSERT INTO supplier_deliveries (supplier_id, delivery_date, details) VALUES (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, supplierId);
                    pst.setDate(2, java.sql.Date.valueOf(date));
                    pst.setString(3, details);
                    pst.executeUpdate();
                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        keys.next();
                        deliveryId = keys.getInt(1);
                    }
                }

                insertItems(con, deliveryId, items);

                for (ItemLine li : items) {
                    addStock(con, li.getProductId(), li.getQuantity());
                }

                con.commit();
                return deliveryId;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Deletes the delivery and reduces stock; blocked if that stock was already sold
    private static void deleteDelivery(int deliveryId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                List<ItemLine> items = loadItemsTx(con, deliveryId);

                for (ItemLine li : items) {
                    int current = getStock(con, li.getProductId());
                    if (current < li.getQuantity()) {
                        throw new SQLException("Cannot delete: stock for " + li.getProductName()
                                + " has already been used (in stock: " + current
                                + ", delivered: " + li.getQuantity() + ")");
                    }
                }

                for (ItemLine li : items) {
                    try (PreparedStatement pst = con.prepareStatement(
                            "UPDATE inventory SET quantity = quantity - ? WHERE product_id = ?")) {
                        pst.setInt(1, li.getQuantity());
                        pst.setInt(2, li.getProductId());
                        pst.executeUpdate();
                    }
                }

                try (PreparedStatement delItems = con.prepareStatement(
                        "DELETE FROM supplier_delivery_items WHERE delivery_id = ?");
                     PreparedStatement delHeader = con.prepareStatement(
                        "DELETE FROM supplier_deliveries WHERE delivery_id = ?")) {
                    delItems.setInt(1, deliveryId);
                    delItems.executeUpdate();
                    delHeader.setInt(1, deliveryId);
                    delHeader.executeUpdate();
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

    private static void insertItems(Connection con, int deliveryId, List<ItemLine> items) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO supplier_delivery_items (delivery_id, product_id, quantity, unit_cost) VALUES (?, ?, ?, ?)")) {
            for (ItemLine li : items) {
                pst.setInt(1, deliveryId);
                pst.setInt(2, li.getProductId());
                pst.setInt(3, li.getQuantity());
                pst.setDouble(4, li.getUnitCost());
                pst.addBatch();
            }
            pst.executeBatch();
        }
    }

    // Adds stock; creates an inventory record if the product does not have one yet
    private static void addStock(Connection con, int productId, int qty) throws SQLException {
        int current = getStock(con, productId);
        if (current < 0) {
            try (PreparedStatement pst = con.prepareStatement(
                    "INSERT INTO inventory (product_id, quantity) VALUES (?, ?)")) {
                pst.setInt(1, productId);
                pst.setInt(2, qty);
                pst.executeUpdate();
            }
        } else {
            try (PreparedStatement pst = con.prepareStatement(
                    "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ?")) {
                pst.setInt(1, qty);
                pst.setInt(2, productId);
                pst.executeUpdate();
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

    private static List<ItemLine> loadItems(int deliveryId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return loadItemsTx(con, deliveryId);
        }
    }

    private static List<ItemLine> loadItemsTx(Connection con, int deliveryId) throws SQLException {
        List<ItemLine> items = new ArrayList<>();
        String sql = "SELECT i.product_id, p.name, i.quantity, i.unit_cost "
                + "FROM supplier_delivery_items i JOIN products p ON i.product_id = p.product_id "
                + "WHERE i.delivery_id = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, deliveryId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    items.add(new ItemLine(
                            rs.getInt("product_id"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("unit_cost")));
                }
            }
        }
        return items;
    }

    private static void loadSuppliers(ObservableList<SupplierItem> list) {
        list.clear();
        String sql = "SELECT supplier_id, name FROM suppliers ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new SupplierItem(rs.getInt("supplier_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            showError("Supplier load error: " + e.getMessage());
        }
    }

    private static void loadProducts(ObservableList<ProductItem> list) {
        list.clear();
        String sql = "SELECT product_id, name FROM products ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new ProductItem(rs.getInt("product_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            showError("Product load error: " + e.getMessage());
        }
    }

    private static void loadDeliveries(ObservableList<DeliveryRow> list) {
        list.clear();
        String sql = "SELECT d.delivery_id, d.supplier_id, d.delivery_date, d.details, s.name AS supplier_name, "
                + "COALESCE(SUM(i.quantity * i.unit_cost), 0) AS total "
                + "FROM supplier_deliveries d "
                + "JOIN suppliers s ON d.supplier_id = s.supplier_id "
                + "LEFT JOIN supplier_delivery_items i ON i.delivery_id = d.delivery_id "
                + "GROUP BY d.delivery_id, d.supplier_id, d.delivery_date, d.details, s.name "
                + "ORDER BY d.delivery_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new DeliveryRow(
                        rs.getInt("delivery_id"),
                        rs.getInt("supplier_id"),
                        rs.getDate("delivery_date").toLocalDate(),
                        rs.getString("supplier_name"),
                        nz(rs.getString("details")),
                        rs.getDouble("total")));
            }
        } catch (SQLException e) {
            showError("Delivery load error: " + e.getMessage());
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