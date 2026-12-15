package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class InventoryView {

    public static class InventoryRow {
        private final int id;
        private final int productId;
        private final String productName;
        private final int quantity;
        private final int reorderLevel;
        private final String lastUpdated;

        public InventoryRow(int id, int productId, String productName, int quantity,
                            int reorderLevel, String lastUpdated) {
            this.id = id;
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.reorderLevel = reorderLevel;
            this.lastUpdated = lastUpdated;
        }

        public int getId() { return id; }
        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getQuantity() { return quantity; }
        public int getReorderLevel() { return reorderLevel; }
        public String getLastUpdated() { return lastUpdated; }

        public boolean isLowStock() {
            return quantity <= reorderLevel;
        }

        public String getStatus() {
            return isLowStock() ? "LOW" : "OK";
        }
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

    public static VBox build() {
        TextField txtId = new TextField();
        txtId.setEditable(false);
        txtId.setPromptText("ID");
        txtId.setPrefWidth(70);

        ComboBox<ProductItem> cmbProduct = new ComboBox<>();
        cmbProduct.setPromptText("Select product");
        cmbProduct.setPrefWidth(280);

        TextField txtQuantity = new TextField();
        txtQuantity.setPromptText("Quantity");
        txtQuantity.setPrefWidth(120);

        TextField txtReorder = new TextField("5");
        txtReorder.setPromptText("Reorder level");
        txtReorder.setPrefWidth(120);

        Button btnSave = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");

        Label lblLow = new Label();
        lblLow.setStyle("-fx-font-weight: bold; -fx-text-fill: #b00020;");

        TableView<InventoryRow> table = new TableView<>();

        TableColumn<InventoryRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(60);

        TableColumn<InventoryRow, String> colProduct = new TableColumn<>("Product");
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colProduct.setPrefWidth(260);

        TableColumn<InventoryRow, Integer> colQty = new TableColumn<>("Quantity");
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colQty.setPrefWidth(100);

        TableColumn<InventoryRow, Integer> colReorder = new TableColumn<>("Reorder Level");
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
        colReorder.setPrefWidth(120);

        TableColumn<InventoryRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setPrefWidth(90);

        TableColumn<InventoryRow, String> colUpdated = new TableColumn<>("Last Updated");
        colUpdated.setCellValueFactory(new PropertyValueFactory<>("lastUpdated"));
        colUpdated.setPrefWidth(200);

        table.getColumns().add(colId);
        table.getColumns().add(colProduct);
        table.getColumns().add(colQty);
        table.getColumns().add(colReorder);
        table.getColumns().add(colStatus);
        table.getColumns().add(colUpdated);

        ObservableList<InventoryRow> data = FXCollections.observableArrayList();
        ObservableList<ProductItem> products = FXCollections.observableArrayList();
        table.setItems(data);
        cmbProduct.setItems(products);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.setRowFactory(tv -> new TableRow<InventoryRow>() {
            @Override
            protected void updateItem(InventoryRow item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if (item.isLowStock()) {
                    setStyle("-fx-background-color: #ffd6d6;");
                } else {
                    setStyle("");
                }
            }
        });

        loadProducts(products);
        loadInventory(data, lblLow);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            for (ProductItem p : products) {
                if (p.getId() == sel.getProductId()) {
                    cmbProduct.setValue(p);
                    break;
                }
            }
            txtQuantity.setText(String.valueOf(sel.getQuantity()));
            txtReorder.setText(String.valueOf(sel.getReorderLevel()));
        });

        btnSave.setOnAction(e -> {
            ProductItem p = cmbProduct.getValue();
            if (p == null) {
                showError("Please select a product.");
                return;
            }
            Integer qty = parseNonNeg(txtQuantity, "Quantity");
            if (qty == null) {
                return;
            }
            Integer reorder = parseNonNeg(txtReorder, "Reorder level");
            if (reorder == null) {
                return;
            }
            String sql = "INSERT INTO inventory (product_id, quantity, reorder_level) VALUES (?, ?, ?)";
            try (Connection con = DBConnection.getConnection()) {
                if (productHasRecord(con, p.getId(), 0)) {
                    showError("This product already has an inventory record. Select it from the table and use Update.");
                    return;
                }
                try (PreparedStatement pst = con.prepareStatement(sql)) {
                    pst.setInt(1, p.getId());
                    pst.setInt(2, qty);
                    pst.setInt(3, reorder);
                    pst.executeUpdate();
                }
                resetForm(txtId, cmbProduct, txtQuantity, txtReorder, table);
                loadInventory(data, lblLow);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an inventory row from the table first.");
                return;
            }
            ProductItem p = cmbProduct.getValue();
            if (p == null) {
                showError("Please select a product.");
                return;
            }
            Integer qty = parseNonNeg(txtQuantity, "Quantity");
            if (qty == null) {
                return;
            }
            Integer reorder = parseNonNeg(txtReorder, "Reorder level");
            if (reorder == null) {
                return;
            }
            int id = Integer.parseInt(txtId.getText());
            String sql = "UPDATE inventory SET product_id = ?, quantity = ?, reorder_level = ? WHERE inventory_id = ?";
            try (Connection con = DBConnection.getConnection()) {
                if (productHasRecord(con, p.getId(), id)) {
                    showError("Another inventory record already exists for this product.");
                    return;
                }
                try (PreparedStatement pst = con.prepareStatement(sql)) {
                    pst.setInt(1, p.getId());
                    pst.setInt(2, qty);
                    pst.setInt(3, reorder);
                    pst.setInt(4, id);
                    pst.executeUpdate();
                }
                resetForm(txtId, cmbProduct, txtQuantity, txtReorder, table);
                loadInventory(data, lblLow);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select an inventory row from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this inventory record?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("DELETE FROM inventory WHERE inventory_id = ?")) {
                pst.setInt(1, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                resetForm(txtId, cmbProduct, txtQuantity, txtReorder, table);
                loadInventory(data, lblLow);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> resetForm(txtId, cmbProduct, txtQuantity, txtReorder, table));

        Label title = new Label("Inventory");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, txtId, cmbProduct);
        HBox row2 = new HBox(10, txtQuantity, txtReorder);
        HBox row3 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear);
        VBox form = new VBox(8, row1, row2, row3, lblLow);

        VBox root = new VBox(15, title, form, table);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void resetForm(TextField txtId, ComboBox<ProductItem> cmbProduct,
                                  TextField txtQuantity, TextField txtReorder,
                                  TableView<InventoryRow> table) {
        txtId.clear();
        cmbProduct.setValue(null);
        txtQuantity.clear();
        txtReorder.setText("5");
        table.getSelectionModel().clearSelection();
    }

    private static boolean productHasRecord(Connection con, int productId, int excludeInventoryId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM inventory WHERE product_id = ? AND inventory_id <> ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, productId);
            pst.setInt(2, excludeInventoryId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static Integer parseNonNeg(TextField field, String label) {
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value < 0) {
                showError(label + " cannot be negative.");
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            showError(label + " must be a whole number.");
            return null;
        }
    }

    private static void loadProducts(ObservableList<ProductItem> products) {
        products.clear();
        String sql = "SELECT product_id, name FROM products ORDER BY product_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                products.add(new ProductItem(rs.getInt("product_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            showError("Product load error: " + e.getMessage());
        }
    }

    private static void loadInventory(ObservableList<InventoryRow> data, Label lblLow) {
        data.clear();
        String sql = "SELECT i.inventory_id, i.product_id, p.name, i.quantity, i.reorder_level, i.last_updated "
                + "FROM inventory i JOIN products p ON i.product_id = p.product_id "
                + "ORDER BY i.inventory_id";
        int lowCount = 0;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("last_updated");
                InventoryRow row = new InventoryRow(
                        rs.getInt("inventory_id"),
                        rs.getInt("product_id"),
                        rs.getString("name"),
                        rs.getInt("quantity"),
                        rs.getInt("reorder_level"),
                        ts == null ? "" : ts.toString());
                data.add(row);
                if (row.isLowStock()) {
                    lowCount++;
                }
            }
        } catch (SQLException e) {
            showError("Load error: " + e.getMessage());
        }
        lblLow.setText(lowCount > 0 ? "Low stock items: " + lowCount : "All stock levels are OK");
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}