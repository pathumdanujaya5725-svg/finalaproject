package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class ProductView {

    private static final String[] SIZE_OPTIONS = {"S", "M", "L", "XL", "XXL"};
    private static final String[] GENDER_OPTIONS = {"Male", "Female", "Unisex"};
    private static final String[] AVAILABILITY_OPTIONS = {"Available", "Out of Stock", "Discontinued"};

    public static class Product {
        private final int id;
        private final String name;
        private final int categoryId;
        private final String categoryName;
        private final String gender;
        private final String size;
        private final String color;
        private final double price;
        private final String barcode;
        private final String availability;

        public Product(int id, String name, int categoryId, String categoryName, String gender,
                       String size, String color, double price, String barcode, String availability) {
            this.id = id;
            this.name = name;
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.gender = gender;
            this.size = size;
            this.color = color;
            this.price = price;
            this.barcode = barcode;
            this.availability = availability;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public int getCategoryId() { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public String getGender() { return gender; }
        public String getSize() { return size; }
        public String getColor() { return color; }
        public double getPrice() { return price; }
        public String getBarcode() { return barcode; }
        public String getAvailability() { return availability; }
    }

    public static class CategoryItem {
        private final int id;
        private final String name;

        public CategoryItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() { return id; }

        @Override
        public String toString() { return name; }
    }

    // Form controls and helper methods
    private static class Form {
        final TextField txtId = new TextField();
        final TextField txtName = new TextField();
        final ComboBox<CategoryItem> cmbCategory = new ComboBox<>();
        final ComboBox<String> cmbGender = new ComboBox<>(FXCollections.observableArrayList(GENDER_OPTIONS));
        final List<CheckBox> sizeBoxes = new ArrayList<>();
        final CheckBox chkAll = new CheckBox("ALL SIZES");
        final TextField txtPrice = new TextField();
        final TextField txtBarcode = new TextField();
        final ComboBox<String> cmbAvailability = new ComboBox<>(FXCollections.observableArrayList(AVAILABILITY_OPTIONS));
        final TextField txtColor = new TextField();
        final Rectangle previewSwatch = new Rectangle(24, 24);
        final ObservableList<String> colors = FXCollections.observableArrayList();
        final ListView<String> lstColors = new ListView<>(colors);

        private boolean syncing = false;

        Form() {
            txtId.setEditable(false);
            txtId.setPromptText("ID");
            txtId.setPrefWidth(70);

            txtName.setPromptText("Product name");
            txtName.setPrefWidth(200);

            cmbCategory.setPromptText("Category");
            cmbCategory.setPrefWidth(180);

            cmbGender.setPromptText("Gender");
            cmbGender.setPrefWidth(120);

            for (String s : SIZE_OPTIONS) {
                sizeBoxes.add(new CheckBox(s));
            }

            chkAll.selectedProperty().addListener((obs, was, now) -> {
                if (syncing) return;
                syncing = true;
                for (CheckBox cb : sizeBoxes) {
                    cb.setSelected(now);
                }
                syncing = false;
            });

            for (CheckBox cb : sizeBoxes) {
                cb.selectedProperty().addListener((obs, was, now) -> {
                    if (syncing) return;
                    syncing = true;
                    chkAll.setSelected(sizeBoxes.stream().allMatch(CheckBox::isSelected));
                    syncing = false;
                });
            }

            txtPrice.setPromptText("Price");
            txtPrice.setPrefWidth(110);

            txtBarcode.setPromptText("Barcode");
            txtBarcode.setPrefWidth(160);

            cmbAvailability.setValue("Available");
            cmbAvailability.setPrefWidth(150);

            txtColor.setPromptText("Color (e.g. Red or #8B4513)");
            txtColor.setPrefWidth(200);

            previewSwatch.setStroke(Color.GRAY);
            previewSwatch.setFill(Color.TRANSPARENT);
            txtColor.textProperty().addListener((obs, oldV, newV) -> previewSwatch.setFill(swatchFill(newV)));

            lstColors.setPrefWidth(250);
            lstColors.setPrefHeight(120);

            lstColors.setCellFactory(lv -> new ListCell<String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        Rectangle sw = new Rectangle(16, 16);
                        sw.setFill(swatchFill(item));
                        sw.setStroke(Color.GRAY);
                        setText(item);
                        setGraphic(sw);
                    }
                }
            });
        }

        String getSizes() {
            List<String> picked = new ArrayList<>();
            for (CheckBox cb : sizeBoxes) {
                if (cb.isSelected()) {
                    picked.add(cb.getText());
                }
            }
            return String.join(",", picked);
        }

        void setSizeSelection(List<String> wanted) {
            syncing = true;
            for (CheckBox cb : sizeBoxes) {
                cb.setSelected(wanted.contains(cb.getText()));
            }
            chkAll.setSelected(sizeBoxes.stream().allMatch(CheckBox::isSelected));
            syncing = false;
        }

        String getColors() {
            return colors.isEmpty() ? null : String.join(",", colors);
        }

        void setColors(String csv) {
            colors.setAll(splitCsv(csv));
        }

        boolean validate() {
            if (txtName.getText().trim().isEmpty()) {
                showError("Please enter a product name.");
                return false;
            }
            if (cmbCategory.getValue() == null) {
                showError("Please select a category.");
                return false;
            }
            if (getSizes().isEmpty()) {
                showError("Please select at least one size.");
                return false;
            }
            try {
                Double.parseDouble(txtPrice.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Price must be a number.");
                return false;
            }
            return true;
        }

        void reset() {
            txtId.clear();
            txtName.clear();
            cmbCategory.setValue(null);
            cmbGender.setValue(null);
            setSizeSelection(new ArrayList<>());
            txtPrice.clear();
            txtBarcode.clear();
            cmbAvailability.setValue("Available");
            txtColor.clear();
            colors.clear();
        }
    }

    public static VBox build() {
        Form f = new Form();
        ObservableList<Product> data = FXCollections.observableArrayList();
        ObservableList<CategoryItem> categories = FXCollections.observableArrayList();
        f.cmbCategory.setItems(categories);

        Button btnSave = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClear = new Button("Clear");
        Button btnAddColor = new Button("Add Color");
        Button btnRemoveColor = new Button("Remove Color");

        // ---------- Search & filter controls ----------
        TextField txtSearch = new TextField();
        txtSearch.setPromptText("Search name or barcode");
        txtSearch.setPrefWidth(220);

        ComboBox<CategoryItem> fCategory = new ComboBox<>(categories);
        fCategory.setPromptText("All categories");
        fCategory.setPrefWidth(170);

        ComboBox<String> fGender = new ComboBox<>(FXCollections.observableArrayList(GENDER_OPTIONS));
        fGender.setPromptText("All genders");
        fGender.setPrefWidth(120);

        ComboBox<String> fSize = new ComboBox<>(FXCollections.observableArrayList(SIZE_OPTIONS));
        fSize.setPromptText("All sizes");
        fSize.setPrefWidth(110);

        TextField fColor = new TextField();
        fColor.setPromptText("Color");
        fColor.setPrefWidth(120);

        TextField fMin = new TextField();
        fMin.setPromptText("Min price");
        fMin.setPrefWidth(110);

        TextField fMax = new TextField();
        fMax.setPromptText("Max price");
        fMax.setPrefWidth(110);

        Button btnSearch = new Button("Search");
        Button btnResetFilter = new Button("Reset");

        TableView<Product> table = new TableView<>();

        TableColumn<Product, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(50);

        TableColumn<Product, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colName.setPrefWidth(160);

        TableColumn<Product, String> colCategory = new TableColumn<>("Category");
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colCategory.setPrefWidth(130);

        TableColumn<Product, String> colGender = new TableColumn<>("Gender");
        colGender.setCellValueFactory(new PropertyValueFactory<>("gender"));
        colGender.setPrefWidth(90);

        TableColumn<Product, String> colSize = new TableColumn<>("Sizes");
        colSize.setCellValueFactory(new PropertyValueFactory<>("size"));
        colSize.setPrefWidth(160);

        TableColumn<Product, String> colColor = new TableColumn<>("Colors");
        colColor.setCellValueFactory(new PropertyValueFactory<>("color"));
        colColor.setPrefWidth(200);

        TableColumn<Product, Double> colPrice = new TableColumn<>("Price");
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colPrice.setPrefWidth(90);

        TableColumn<Product, String> colBarcode = new TableColumn<>("Barcode");
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colBarcode.setPrefWidth(120);

        TableColumn<Product, String> colAvailability = new TableColumn<>("Availability");
        colAvailability.setCellValueFactory(new PropertyValueFactory<>("availability"));
        colAvailability.setPrefWidth(120);

        table.getColumns().add(colId);
        table.getColumns().add(colName);
        table.getColumns().add(colCategory);
        table.getColumns().add(colGender);
        table.getColumns().add(colSize);
        table.getColumns().add(colColor);
        table.getColumns().add(colPrice);
        table.getColumns().add(colBarcode);
        table.getColumns().add(colAvailability);
        table.setItems(data);
        VBox.setVgrow(table, Priority.ALWAYS);

        loadCategories(categories);

        // Result count label සහ table හිස් වුණාම පෙන්වන message එක
        Label lblCount = new Label();
        lblCount.setStyle("-fx-font-weight: bold; -fx-text-fill: #0B3B33;");
        table.setPlaceholder(new Label("No products found. Try changing the search or filters."));

        // Filter values අනුව table එක refresh කරන method එක
        Runnable refresh = () -> {
            ProductSearch.Criteria c = new ProductSearch.Criteria();
            c.text = txtSearch.getText();
            c.categoryId = fCategory.getValue() == null ? null : fCategory.getValue().getId();
            c.gender = fGender.getValue();
            c.size = fSize.getValue();
            c.color = fColor.getText();
            try {
                c.minPrice = parsePrice(fMin.getText(), "Min price");
                c.maxPrice = parsePrice(fMax.getText(), "Max price");
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
                return;
            }
            try {
                List<ProductSearch.Row> rows = ProductSearch.search(c);
                int total = ProductSearch.search(new ProductSearch.Criteria()).size();

                data.clear();
                for (ProductSearch.Row r : rows) {
                    data.add(new Product(r.id, r.name, r.categoryId, r.category, r.gender,
                            r.sizes, r.colors, r.price, r.barcode, r.availability));
                }

                boolean filtered = notBlank(txtSearch.getText())
                        || fCategory.getValue() != null
                        || fGender.getValue() != null
                        || fSize.getValue() != null
                        || notBlank(fColor.getText())
                        || notBlank(fMin.getText())
                        || notBlank(fMax.getText());

                if (filtered) {
                    lblCount.setText("Showing " + rows.size() + " of " + total + " products");
                } else {
                    lblCount.setText("Total products: " + total);
                }
            } catch (SQLException ex) {
                showError("Search error: " + ex.getMessage());
            }
        };
        refresh.run();

        btnSearch.setOnAction(e -> refresh.run());
        txtSearch.setOnAction(e -> refresh.run());
        fMin.setOnAction(e -> refresh.run());
        fMax.setOnAction(e -> refresh.run());
        fColor.setOnAction(e -> refresh.run());

        btnResetFilter.setOnAction(e -> {
            txtSearch.clear();
            fCategory.setValue(null);
            fGender.setValue(null);
            fSize.setValue(null);
            fColor.clear();
            fMin.clear();
            fMax.clear();
            refresh.run();
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, sel) -> {
            if (sel == null) {
                return;
            }
            f.txtId.setText(String.valueOf(sel.getId()));
            f.txtName.setText(sel.getName());
            for (CategoryItem c : categories) {
                if (c.getId() == sel.getCategoryId()) {
                    f.cmbCategory.setValue(c);
                    break;
                }
            }
            f.cmbGender.setValue(blankToNull(sel.getGender()));
            f.setSizeSelection(splitCsv(sel.getSize()));
            f.setColors(sel.getColor());
            f.txtPrice.setText(String.valueOf(sel.getPrice()));
            f.txtBarcode.setText(sel.getBarcode());
            f.cmbAvailability.setValue(sel.getAvailability().isEmpty() ? "Available" : sel.getAvailability());
        });

        Runnable addColor = () -> {
            String c = f.txtColor.getText().trim();
            if (c.isEmpty()) {
                return;
            }
            boolean exists = f.colors.stream().anyMatch(x -> x.equalsIgnoreCase(c));
            if (!exists) {
                f.colors.add(c);
            }
            f.txtColor.clear();
            f.txtColor.requestFocus();
        };
        btnAddColor.setOnAction(e -> addColor.run());
        f.txtColor.setOnAction(e -> addColor.run());

        btnRemoveColor.setOnAction(e -> {
            String sel = f.lstColors.getSelectionModel().getSelectedItem();
            if (sel != null) {
                f.colors.remove(sel);
            }
        });

        btnSave.setOnAction(e -> {
            if (!f.validate()) {
                return;
            }
            String sql = "INSERT INTO products (name, category_id, gender, size, color, price, barcode, availability) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                bind(pst, f);
                pst.executeUpdate();
                f.reset();
                table.getSelectionModel().clearSelection();
                refresh.run();
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (f.txtId.getText().isEmpty()) {
                showError("Select a product from the table first.");
                return;
            }
            if (!f.validate()) {
                return;
            }
            String sql = "UPDATE products SET name = ?, category_id = ?, gender = ?, size = ?, color = ?, "
                    + "price = ?, barcode = ?, availability = ? WHERE product_id = ?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement(sql)) {
                bind(pst, f);
                pst.setInt(9, Integer.parseInt(f.txtId.getText()));
                pst.executeUpdate();
                f.reset();
                table.getSelectionModel().clearSelection();
                refresh.run();
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (f.txtId.getText().isEmpty()) {
                showError("Select a product from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this product?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("DELETE FROM products WHERE product_id = ?")) {
                pst.setInt(1, Integer.parseInt(f.txtId.getText()));
                pst.executeUpdate();
                f.reset();
                table.getSelectionModel().clearSelection();
                refresh.run();
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> {
            f.reset();
            table.getSelectionModel().clearSelection();
        });

        Label title = new Label("Product");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        HBox row1 = new HBox(10, f.txtId, f.txtName, f.cmbCategory, f.cmbGender);

        HBox sizeRow = new HBox(12);
        sizeRow.getChildren().add(new Label("Sizes:"));
        sizeRow.getChildren().addAll(f.sizeBoxes);
        sizeRow.getChildren().add(f.chkAll);

        HBox row3 = new HBox(10, f.txtPrice, f.txtBarcode, f.cmbAvailability);

        HBox colorInput = new HBox(10, f.txtColor, f.previewSwatch, btnAddColor, btnRemoveColor);
        VBox colorBox = new VBox(6, new Label("Colors:"), colorInput, f.lstColors);

        HBox row5 = new HBox(10, btnSave, btnUpdate, btnDelete, btnClear);

        VBox form = new VBox(10, row1, sizeRow, row3, colorBox, row5);

        // Search & filter bar + result count
        HBox filterRow1 = new HBox(10, txtSearch, fCategory, fGender, fSize, fColor);
        HBox filterRow2 = new HBox(10, new Label("Price:"), fMin, fMax, btnSearch, btnResetFilter);
        VBox filterBox = new VBox(8, new Label("Search & filter:"), filterRow1, filterRow2, lblCount);

        VBox root = new VBox(15, title, form, filterBox, table);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #e9e4df;");
        return root;
    }

    private static void bind(PreparedStatement pst, Form f) throws SQLException {
        pst.setString(1, f.txtName.getText().trim());
        pst.setInt(2, f.cmbCategory.getValue().getId());
        pst.setString(3, f.cmbGender.getValue());
        pst.setString(4, f.getSizes());
        pst.setString(5, f.getColors());
        pst.setDouble(6, Double.parseDouble(f.txtPrice.getText().trim()));
        pst.setString(7, blankToNull(f.txtBarcode.getText()));
        pst.setString(8, f.cmbAvailability.getValue());
    }

    private static void loadCategories(ObservableList<CategoryItem> categories) {
        categories.clear();
        String sql = "SELECT category_id, name FROM categories ORDER BY category_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                categories.add(new CategoryItem(rs.getInt("category_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            showError("Category load error: " + e.getMessage());
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static Double parsePrice(String text, String label) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a number.");
        }
    }

    private static List<String> splitCsv(String csv) {
        List<String> out = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return out;
        }
        for (String part : csv.split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    private static Color toColor(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Color.web(text.trim().toLowerCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static Color swatchFill(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Color.TRANSPARENT;
        }
        Color c = toColor(text);
        return c != null ? c : Color.LIGHTGRAY;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}