package lk.ijse.chillzy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

public class CategoryView {

    public static class Category {
        private final int id;
        private final String name;

        public Category(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }

    @SuppressWarnings("unchecked")
    public static VBox build() {
        VBox root;
        try {
            root = FXMLLoader.load(CategoryView.class.getResource("/views/category.fxml"));
        } catch (IOException e) {
            e.printStackTrace();
            return new VBox(new Label("Category load error"));
        }

       
        TextField txtId = findTextField(root, "ID");
        TextField txtName = findTextField(root, "Category name");
        Button btnSave = findButton(root, "Save");
        Button btnUpdate = findButton(root, "Update");
        Button btnDelete = findButton(root, "Delete");
        Button btnClear = findButton(root, "Clear");
        TableView<Category> table = (TableView<Category>) findFirst(root, TableView.class);

        if (txtId == null || txtName == null || table == null) {
            return new VBox(new Label("Category FXML fields not found"));
        }

        // Table columns setup
        TableColumn<Category, Integer> colId = (TableColumn<Category, Integer>) table.getColumns().get(0);
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Category, String> colName = (TableColumn<Category, String>) table.getColumns().get(1);
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));

        ObservableList<Category> data = FXCollections.observableArrayList();
        table.setItems(data);
        loadCategories(data);

       
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, sel) -> {
            if (sel != null) {
                txtId.setText(String.valueOf(sel.getId()));
                txtName.setText(sel.getName());
            }
        });

        btnSave.setOnAction(e -> {
            String name = txtName.getText().trim();
            if (name.isEmpty()) {
                showError("Please enter a category name.");
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("INSERT INTO categories (name) VALUES (?)")) {
                pst.setString(1, name);
                pst.executeUpdate();
                clearForm(txtId, txtName, table);
                loadCategories(data);
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            String name = txtName.getText().trim();
            if (txtId.getText().isEmpty()) {
                showError("Select a category from the table first.");
                return;
            }
            if (name.isEmpty()) {
                showError("Please enter a category name.");
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("UPDATE categories SET name = ? WHERE category_id = ?")) {
                pst.setString(1, name);
                pst.setInt(2, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                clearForm(txtId, txtName, table);
                loadCategories(data);
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a category from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this category?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement pst = con.prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
                pst.setInt(1, Integer.parseInt(txtId.getText()));
                pst.executeUpdate();
                clearForm(txtId, txtName, table);
                loadCategories(data);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> clearForm(txtId, txtName, table));

        return root;
    }

    

    private static List<Node> allNodes(Node node) {
        List<Node> list = new ArrayList<>();
        list.add(node);
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                list.addAll(allNodes(child));
            }
        }
        return list;
    }

    private static Node findFirst(Node root, Class<?> type) {
        for (Node n : allNodes(root)) {
            if (type.isInstance(n)) {
                return n;
            }
        }
        return null;
    }

    private static TextField findTextField(Node root, String prompt) {
        for (Node n : allNodes(root)) {
            if (n instanceof TextField && prompt.equals(((TextField) n).getPromptText())) {
                return (TextField) n;
            }
        }
        return null;
    }

    private static Button findButton(Node root, String text) {
        for (Node n : allNodes(root)) {
            if (n instanceof Button && text.equals(((Button) n).getText())) {
                return (Button) n;
            }
        }
        return null;
    }

   
    private static void clearForm(TextField txtId, TextField txtName, TableView<Category> table) {
        txtId.clear();
        txtName.clear();
        table.getSelectionModel().clearSelection();
    }

    private static void loadCategories(ObservableList<Category> data) {
        data.clear();
        String sql = "SELECT category_id, name FROM categories ORDER BY category_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                data.add(new Category(rs.getInt("category_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            showError("Load error: " + e.getMessage());
        }
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}