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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

public class PaymentView {

    public static final String[] METHODS = {"Cash", "Bank Card", "Koko Payment"};

    public static class OrderItem {
        private final int id;
        private final double total;
        private final String label;

        public OrderItem(int id, double total, String label) {
            this.id = id;
            this.total = total;
            this.label = label;
        }

        public int getId() { return id; }
        public double getTotal() { return total; }

        @Override
        public String toString() { return label; }
    }

    public static class PaymentRow {
        private final int id;
        private final int orderId;
        private final String customer;
        private final String method;
        private final double amount;
        private final String date;

        public PaymentRow(int id, int orderId, String customer, String method, double amount, String date) {
            this.id = id;
            this.orderId = orderId;
            this.customer = customer;
            this.method = method;
            this.amount = amount;
            this.date = date;
        }

        public int getId() { return id; }
        public int getOrderId() { return orderId; }
        public String getCustomer() { return customer; }
        public String getMethod() { return method; }
        public double getAmount() { return amount; }
        public String getDate() { return date; }
    }

    @SuppressWarnings("unchecked")
    public static VBox build() {
        VBox root;
        try {
            root = FXMLLoader.load(PaymentView.class.getResource("/views/payment.fxml"));
        } catch (IOException e) {
            e.printStackTrace();
            return new VBox(new Label("Payment load error"));
        }

        TextField txtId = find(root, "txtPaymentId");
        ComboBox<OrderItem> cmbOrder = find(root, "cmbOrder");
        ComboBox<String> cmbMethod = find(root, "cmbMethod");
        TextField txtAmount = find(root, "txtAmount");
        Label lblBalance = find(root, "lblBalance");
        Button btnSave = find(root, "btnSave");
        Button btnUpdate = find(root, "btnUpdate");
        Button btnDelete = find(root, "btnDelete");
        Button btnClear = find(root, "btnClear");
        TableView<PaymentRow> tblPayments = find(root, "tblPayments");

        ObservableList<OrderItem> orders = FXCollections.observableArrayList();
        ObservableList<PaymentRow> payments = FXCollections.observableArrayList();

        cmbOrder.setItems(orders);
        cmbMethod.setItems(FXCollections.observableArrayList(METHODS));
        tblPayments.setItems(payments);
        addColumns(tblPayments);

        loadOrders(orders);
        loadPayments(payments);

        Runnable reset = () -> {
            txtId.clear();
            cmbOrder.setValue(null);
            cmbMethod.setValue(null);
            txtAmount.clear();
            lblBalance.setText("Select an order to see its balance.");
            tblPayments.getSelectionModel().clearSelection();
        };

        cmbOrder.valueProperty().addListener((obs, oldV, sel) ->
                lblBalance.setText(balanceText(sel, -1)));

        tblPayments.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
            if (sel == null) {
                return;
            }
            txtId.setText(String.valueOf(sel.getId()));
            cmbOrder.setValue(findOrder(orders, sel.getOrderId()));
            cmbMethod.setValue(sel.getMethod());
            txtAmount.setText(String.valueOf(sel.getAmount()));
            lblBalance.setText(balanceText(cmbOrder.getValue(), sel.getId()));
        });

        btnSave.setOnAction(e -> {
            if (!txtId.getText().isEmpty()) {
                showError("This payment is already saved. Select it in the table to update.");
                return;
            }
            try {
                OrderItem order = cmbOrder.getValue();
                double tendered = parseAmount(txtAmount.getText());
                // checkPayment balance එකට සීමා කරලා amount එක return කරයි (database එකට save වෙන්නේ මෙයයි)
                double amount = checkPayment(order, cmbMethod.getValue(), txtAmount.getText(), -1);
                double change = Math.max(0, tendered - amount);

                insertPayment(order.getId(), cmbMethod.getValue(), amount);
                refreshOrderStatus(order.getId());
                showInfo(change > 0
                        ? String.format("Payment saved. Change: %.2f", change)
                        : "Payment saved.");

                printReceiptSafely(order.getId(), tendered, change);

                reset.run();
                loadOrders(orders);
                loadPayments(payments);
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Save error: " + ex.getMessage());
            }
        });

        btnUpdate.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a payment from the table first.");
                return;
            }
            try {
                int paymentId = Integer.parseInt(txtId.getText());
                OrderItem order = cmbOrder.getValue();
                double amount = checkPayment(order, cmbMethod.getValue(), txtAmount.getText(), paymentId);
                updatePayment(paymentId, order.getId(), cmbMethod.getValue(), amount);
                showInfo("Payment updated.");
                reset.run();
                loadOrders(orders);
                loadPayments(payments);
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Update error: " + ex.getMessage());
            }
        });

        btnDelete.setOnAction(e -> {
            if (txtId.getText().isEmpty()) {
                showError("Select a payment from the table first.");
                return;
            }
            boolean confirmed = new Alert(Alert.AlertType.CONFIRMATION, "Delete this payment?")
                    .showAndWait()
                    .filter(r -> r == ButtonType.OK)
                    .isPresent();
            if (!confirmed) {
                return;
            }
            try {
                deletePayment(Integer.parseInt(txtId.getText()));
                showInfo("Payment deleted.");
                reset.run();
                loadOrders(orders);
                loadPayments(payments);
            } catch (SQLException ex) {
                showError("Delete error: " + ex.getMessage());
            }
        });

        btnClear.setOnAction(e -> reset.run());

        return root;
    }

    // ---------- Receipt ----------

    // Receipt error එකක් ආවොත් payment එක rollback කරන්නේ නැහැ, error එක පමණක් පෙන්වනවා
    private static void printReceiptSafely(int orderId, double tendered, double change) {
        try {
            ReceiptPrinter.openPdf(ReceiptPrinter.printReceipt(orderId, tendered, change));
        } catch (Exception ex) {
            showError("Receipt error: " + ex.getMessage());
        }
    }

    // ---------- Validation ----------

    private static double parseAmount(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("Amount must be a number.");
        }
    }

    // Balance එකට වඩා ගෙවුවොත් balance එක පමණක් return කරයි (ඉතිරිය change ලෙස receipt එකේ පෙන්වයි)
    private static double checkPayment(OrderItem order, String method, String amountText, int excludePaymentId)
            throws SQLException {
        if (order == null) {
            throw new IllegalArgumentException("Select an order.");
        }
        if (method == null) {
            throw new IllegalArgumentException("Select a payment method.");
        }
        double given = parseAmount(amountText);
        if (given <= 0) {
            throw new IllegalArgumentException("Amount must be greater than 0.");
        }
        double balance = order.getTotal() - paidFor(order.getId(), excludePaymentId);
        if (balance <= 0) {
            throw new IllegalArgumentException("This order is already fully paid.");
        }
        return Math.min(given, balance);
    }

    private static double paidFor(int orderId, int excludePaymentId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE order_id = ? AND payment_id <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, orderId);
            pst.setInt(2, excludePaymentId);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    private static String balanceText(OrderItem order, int excludePaymentId) {
        if (order == null) {
            return "Select an order to see its balance.";
        }
        try {
            double paid = paidFor(order.getId(), excludePaymentId);
            double balance = order.getTotal() - paid;
            return String.format("Total: %.2f  |  Paid: %.2f  |  Balance: %.2f",
                    order.getTotal(), paid, balance);
        } catch (SQLException e) {
            return "Balance load error: " + e.getMessage();
        }
    }

    // ---------- Order status ----------

    private static void refreshOrderStatus(int orderId) throws SQLException {
        String sql = "UPDATE orders o SET o.status = CASE "
                + "WHEN o.total > 0 AND (SELECT COALESCE(SUM(p.amount), 0) FROM payments p "
                + "WHERE p.order_id = o.order_id) >= o.total - 0.001 THEN 'Completed' "
                + "ELSE 'Pending' END "
                + "WHERE o.order_id = ? AND o.status <> 'Cancelled'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, orderId);
            pst.executeUpdate();
        }
    }

    // ---------- Database ----------

    private static void insertPayment(int orderId, String method, double amount) throws SQLException {
        String sql = "INSERT INTO payments (order_id, payment_method, amount) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, orderId);
            pst.setString(2, method);
            pst.setDouble(3, amount);
            pst.executeUpdate();
        }
    }

    private static void updatePayment(int paymentId, int newOrderId, String method, double amount)
            throws SQLException {
        int oldOrderId = getPaymentOrderId(paymentId);
        String sql = "UPDATE payments SET order_id = ?, payment_method = ?, amount = ? WHERE payment_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, newOrderId);
            pst.setString(2, method);
            pst.setDouble(3, amount);
            pst.setInt(4, paymentId);
            pst.executeUpdate();
        }
        refreshOrderStatus(newOrderId);
        if (oldOrderId != newOrderId) {
            refreshOrderStatus(oldOrderId);
        }
    }

    private static void deletePayment(int paymentId) throws SQLException {
        int orderId = getPaymentOrderId(paymentId);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("DELETE FROM payments WHERE payment_id = ?")) {
            pst.setInt(1, paymentId);
            pst.executeUpdate();
        }
        refreshOrderStatus(orderId);
    }

    private static int getPaymentOrderId(int paymentId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("SELECT order_id FROM payments WHERE payment_id = ?")) {
            pst.setInt(1, paymentId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Payment not found: " + paymentId);
    }

    private static void loadOrders(ObservableList<OrderItem> list) {
        list.clear();
        String sql = "SELECT o.order_id, o.total, c.name FROM orders o "
                + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                + "WHERE o.status <> 'Cancelled' AND o.status <> 'Completed' ORDER BY o.order_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt(1);
                double total = rs.getDouble(2);
                String customer = rs.getString(3);
                String label = "Order #" + id + " - " + (customer == null ? "Walk-in" : customer)
                        + " - " + String.format("%,.2f", total);
                list.add(new OrderItem(id, total, label));
            }
        } catch (SQLException e) {
            showError("Load orders error: " + e.getMessage());
        }
    }

    private static void loadPayments(ObservableList<PaymentRow> list) {
        list.clear();
        String sql = "SELECT p.payment_id, p.order_id, c.name, p.payment_method, p.amount, p.payment_date "
                + "FROM payments p "
                + "JOIN orders o ON o.order_id = p.order_id "
                + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                + "ORDER BY p.payment_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new PaymentRow(
                        rs.getInt(1),
                        rs.getInt(2),
                        rs.getString(3) == null ? "Walk-in" : rs.getString(3),
                        rs.getString(4),
                        rs.getDouble(5),
                        rs.getString(6)));
            }
        } catch (SQLException e) {
            showError("Load payments error: " + e.getMessage());
        }
    }

    // ---------- Table columns ----------

    private static void addColumns(TableView<PaymentRow> table) {
        TableColumn<PaymentRow, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(70);

        TableColumn<PaymentRow, Integer> colOrder = new TableColumn<>("Order");
        colOrder.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colOrder.setPrefWidth(90);

        TableColumn<PaymentRow, String> colCustomer = new TableColumn<>("Customer");
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customer"));
        colCustomer.setPrefWidth(240);

        TableColumn<PaymentRow, String> colMethod = new TableColumn<>("Method");
        colMethod.setCellValueFactory(new PropertyValueFactory<>("method"));
        colMethod.setPrefWidth(160);

        TableColumn<PaymentRow, Double> colAmount = new TableColumn<>("Amount");
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colAmount.setPrefWidth(140);

        TableColumn<PaymentRow, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colDate.setPrefWidth(220);

        table.getColumns().add(colId);
        table.getColumns().add(colOrder);
        table.getColumns().add(colCustomer);
        table.getColumns().add(colMethod);
        table.getColumns().add(colAmount);
        table.getColumns().add(colDate);
    }

    // ---------- Helpers ----------

    @SuppressWarnings("unchecked")
    private static <T extends Node> T find(Parent root, String id) {
        return (T) root.lookup("#" + id);
    }

    private static OrderItem findOrder(ObservableList<OrderItem> list, int id) {
        for (OrderItem item : list) {
            if (item.getId() == id) {
                return item;
            }
        }
        return null;
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private static void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}