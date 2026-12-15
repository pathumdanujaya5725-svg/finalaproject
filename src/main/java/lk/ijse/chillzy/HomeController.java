package lk.ijse.chillzy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;

public class HomeController {

    @FXML private BorderPane mainPane;
    @FXML private VBox dashboardView;
    @FXML private Label lblWelcome;

    @FXML private Label lblTotalCustomers;
    @FXML private Label lblTodayOrders;
    @FXML private Label lblPendingServices;
    @FXML private Label lblTotalProducts;

    private ScrollPane dashboardScroll;

    public void setUserInfo(String name, String role) {
        lblWelcome.setText("Welcome " + name + " (" + role + ")");

        StyleUtil.attach(mainPane, "home.css");
        StyleUtil.addClass(mainPane, "page-home");
        if (mainPane.getTop() != null) StyleUtil.addClass(mainPane.getTop(), "header-bar");
        StyleUtil.addClass(dashboardView, "content-area");
        decorateSidebar();

        mainPane.setCenter(buildDashboard());
        ThemeManager.applyTheme(mainPane);
    }

  private void decorateSidebar() {
    Node left = mainPane.getLeft();
    VBox side = null;
    if (left instanceof ScrollPane && ((ScrollPane) left).getContent() instanceof VBox) {
        side = (VBox) ((ScrollPane) left).getContent();
    } else if (left instanceof VBox) {
        side = (VBox) left;
    }
    if (side == null) return;

    StyleUtil.addClass(side, "sidebar");
    String role = Session.getRole();

    for (Node n : side.getChildren()) {
        if (!(n instanceof Button)) continue;
        Button b = (Button) n;
        StyleUtil.addClass(b, "sidebar-button");
        if ("Dashboard".equals(b.getText())) StyleUtil.addClass(b, "sidebar-button-active");
        if ("Logout".equals(b.getText())) StyleUtil.addClass(b, "btn-logout");

        
        if (!"Logout".equals(b.getText()) && !RoleAccess.canAccess(role, b.getText())) {
            b.setVisible(false);
            b.setManaged(false);
        }
    }
}
    private void markActive(Button clicked) {
        if (!(mainPane.getLeft() instanceof VBox)) return;
        for (Node n : ((VBox) mainPane.getLeft()).getChildren()) {
            if (n instanceof Button) n.getStyleClass().remove("sidebar-button-active");
        }
        StyleUtil.addClass(clicked, "sidebar-button-active");
    }

          private void show(Node content, String screenCss, String pageClass) {
        if (screenCss != null) StyleUtil.attach(mainPane, screenCss);
        StyleUtil.decorate(content, pageClass);
        mainPane.setCenter(content);
        ThemeManager.applyTheme(mainPane);
    }
    @FXML
    private void handleMenu(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        String text = clicked.getText();
        markActive(clicked);

        switch (text) {
            case "Dashboard":         mainPane.setCenter(buildDashboard()); ThemeManager.applyTheme(mainPane); break;
            case "Category":          show(CategoryView.build(), "category.css", "page-category"); break;
            case "Supplier":          show(SupplierView.build(), "supplier.css", "page-supplier"); break;
            case "Customer":          show(CustomerView.build(), "customer.css", "page-customer"); break;
            case "Product":           show(ProductView.build(), "product.css", "page-product"); break;
            case "Inventory":         show(InventoryView.build(), "inventory.css", "page-inventory"); break;
            case "Order":             show(OrderView.build(), "order.css", "page-order"); break;
            case "Payment":           show(PaymentView.build(), "payment.css", "page-payment"); break;
            case "Service Request":   show(ServiceRequestView.build(), "service.css", "page-service"); break;
            case "Supplier Delivery": show(SupplierDeliveryView.build(), "delivery.css", "page-delivery"); break;
            case "Return / Exchange": show(ReturnExchangeView.build(), "return.css", "page-return"); break;
            case "Employee":          show(EmployeeView.build(), "employee.css", "page-employee"); break;
            case "Settings":          show(SettingsView.build(), null, null); break;
            default:                  show(createPlaceholder(text), null, null); break;
        }
    }

       @FXML
    void handleLogout(ActionEvent event) throws IOException {
        Session.clear();
        Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
        Chillzy.switchScene(root);
    }

    private ScrollPane buildDashboard() {
        dashboardView.getChildren().clear();
        dashboardView.setSpacing(24);
        dashboardView.setPadding(new Insets(28));

        double customers = queryNumber("SELECT COUNT(*) FROM customers");
        double todayOrders = queryNumber(
                "SELECT COUNT(*) FROM orders WHERE DATE(order_date) = CURDATE()");
        double pending = queryNumber(
                "SELECT COUNT(*) FROM service_requests WHERE status = 'Pending'");
        double products = queryNumber("SELECT COUNT(*) FROM products");
        double lowStock = queryNumber(
                "SELECT COUNT(*) FROM inventory WHERE quantity <= reorder_level");
        double todaySales = queryNumber(
                "SELECT COALESCE(SUM(total), 0) FROM orders " +
                "WHERE DATE(order_date) = CURDATE() AND status <> 'Cancelled'");

        HBox row1 = new HBox(20,
                buildStatCard("Total Customers", String.format("%,.0f", customers),
                        "Registered customers"),
                buildStatCard("Today's Orders", String.format("%,.0f", todayOrders),
                        "Orders placed today"),
                buildStatCard("Pending Services", String.format("%,.0f", pending),
                        "Service requests waiting"),
                buildStatCard("Total Products", String.format("%,.0f", products),
                        "Products in catalog"));

        HBox row2 = new HBox(20,
                buildStatCard("Low Stock Items", String.format("%,.0f", lowStock),
                        "Stock at or below reorder level"),
                buildStatCard("Today's Sales", String.format("%,.2f", todaySales),
                        "Orders today (excl. cancelled)"));

        dashboardView.getChildren().addAll(row1, row2, buildEarningsChart(), buildTopSelling());

       if (dashboardScroll == null) {
      dashboardScroll = new ScrollPane(dashboardView);
      dashboardScroll.setFitToWidth(true);
    }
      applyDashboardBackground(dashboardScroll);
      return dashboardScroll;
    }
    
    private void applyDashboardBackground(ScrollPane pane) {
    java.net.URL url = getClass().getResource("/Image/dashboard-bg.jpg");
    if (url == null) {
        System.err.println("Dashboard background image not found: /Image/dashboard-bg.jpg");
        return;
    }
    BackgroundImage bg = new BackgroundImage(
            new Image(url.toExternalForm()),
            BackgroundRepeat.NO_REPEAT,
            BackgroundRepeat.NO_REPEAT,
            BackgroundPosition.CENTER,
            new BackgroundSize(100, 100, true, true, false, true));
    pane.setBackground(new Background(bg));
    pane.setStyle("-fx-background-color: transparent;");
}

    private VBox buildStatCard(String title, String value, String note) {
        Label lblTitle = new Label(title);
        lblTitle.getStyleClass().add("stat-title");

        Label lblValue = new Label(value);
        lblValue.getStyleClass().add("stat-value");

        Label lblNote = new Label(note);
        lblNote.getStyleClass().add("stat-note");

        VBox card = new VBox(8, lblTitle, lblValue, lblNote);
        card.setPadding(new Insets(20, 24, 20, 24));
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("stat-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox buildEarningsChart() {
        String[] months = {"JAN", "FEB", "MAR", "APR", "MAY", "JUN",
                           "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"};
        double[] totals = new double[12];

        String sql = "SELECT MONTH(order_date), COALESCE(SUM(total), 0) FROM orders " +
                     "WHERE YEAR(order_date) = YEAR(CURDATE()) AND status <> 'Cancelled' " +
                     "GROUP BY MONTH(order_date)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                int month = rs.getInt(1);
                if (month >= 1 && month <= 12) {
                    totals[month - 1] = rs.getDouble(2);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        
        final int steps = 12;
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName("Sales");

        for (int i = 0; i < 11; i++) {
            double p0 = totals[Math.max(i - 1, 0)];
            double p1 = totals[i];
            double p2 = totals[i + 1];
            double p3 = totals[Math.min(i + 2, 11)];
            for (int s = 0; s < steps; s++) {
                double t = (double) s / steps;
                double y = 0.5 * ((2 * p1)
                        + (-p0 + p2) * t
                        + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
                        + (-p0 + 3 * p1 - 3 * p2 + p3) * t * t * t);
                series.getData().add(new XYChart.Data<>(i + t, Math.max(0, y)));
            }
        }
        // Last month point
        series.getData().add(new XYChart.Data<>(11, totals[11]));

        // X axis: month names
        NumberAxis xAxis = new NumberAxis(0, 11, 1);
        xAxis.setAutoRanging(false);
        xAxis.setMinorTickVisible(false);
        xAxis.setTickLabelFormatter(new StringConverter<Number>() {
            @Override
            public String toString(Number n) {
                int idx = (int) Math.round(n.doubleValue());
                boolean whole = Math.abs(n.doubleValue() - idx) < 0.001;
                return whole && idx >= 0 && idx < 12 ? months[idx] : "";
            }

            @Override
            public Number fromString(String s) {
                return 0;
            }
        });

        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setCreateSymbols(true);   
        chart.setAnimated(false);
        chart.setVerticalGridLinesVisible(false);
        chart.setPrefHeight(320);
        chart.getData().add(series);

        
        for (XYChart.Data<Number, Number> point : series.getData()) {
            double x = point.getXValue().doubleValue();
            boolean realMonth = Math.abs(x - Math.round(x)) < 0.001;
            if (!realMonth) {
                continue;
            }
            int idx = (int) Math.round(x);
            double value = totals[idx];
            String text = months[idx] + " : " + String.format("%,.2f", value);
            point.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    node.getStyleClass().add("month-point");
                    Tooltip tip = new Tooltip(text);
                    tip.setShowDelay(javafx.util.Duration.millis(100));
                    Tooltip.install(node, tip);
                }
            });
            if (point.getNode() != null) {
                point.getNode().getStyleClass().add("month-point");
                Tooltip tip = new Tooltip(text);
                tip.setShowDelay(javafx.util.Duration.millis(100));
                Tooltip.install(point.getNode(), tip);
            }
        }

        Label title = new Label("Earnings");
        title.getStyleClass().add("section-title");

        VBox box = new VBox(12, title, chart);
        box.setPadding(new Insets(20));
        box.getStyleClass().add("chart-box");
        return box;
    }

    private VBox buildTopSelling() {
        Label title = new Label("Top Selling");
        title.getStyleClass().add("section-title");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(10);

        String[] headers = {"Name", "Category", "Status", "Sold", "Total sales"};
        double[] widths = {30, 25, 18, 12, 15};
        for (double w : widths) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(w);
            grid.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < headers.length; i++) {
            Label h = new Label(headers[i]);
            h.getStyleClass().add("table-header");
            grid.add(h, i, 0);
        }
        grid.add(new Separator(), 0, 1, 5, 1);

        String sql = "SELECT p.name, c.name, COALESCE(i.quantity, 0), " +
                     "SUM(oi.quantity), SUM(oi.quantity * oi.unit_price) " +
                     "FROM order_items oi " +
                     "JOIN orders o ON o.order_id = oi.order_id " +
                     "JOIN products p ON p.product_id = oi.product_id " +
                     "JOIN categories c ON c.category_id = p.category_id " +
                     "LEFT JOIN inventory i ON i.product_id = p.product_id " +
                     "WHERE o.status <> 'Cancelled' " +
                     "GROUP BY p.product_id, p.name, c.name, i.quantity " +
                     "ORDER BY SUM(oi.quantity) DESC LIMIT 5";

        int row = 2;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                int stock = rs.getInt(3);

                grid.add(cell(rs.getString(1)), 0, row);
                grid.add(cell(rs.getString(2)), 1, row);
                grid.add(statusCell(stock), 2, row);
                grid.add(cell(String.valueOf(rs.getInt(4))), 3, row);
                grid.add(cell(String.format("%,.2f", rs.getDouble(5))), 4, row);
                row++;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        if (row == 2) {
            grid.add(cell("No sales yet"), 0, 2, 5, 1);
        }

        VBox box = new VBox(12, title, grid);
        box.setPadding(new Insets(20));
        box.getStyleClass().add("table-box");
        return box;
    }

    private Label cell(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("table-cell");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private Label statusCell(int stock) {
        Label l = new Label(stock > 0 ? "In Stock" : "Out of Stock");
        l.getStyleClass().add("status-label");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private double queryNumber(String sql) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private VBox createPlaceholder(String title) {
        Label lbl = new Label(title + " - coming soon");
        VBox box = new VBox(lbl);
        box.setPadding(new Insets(28));
        return box;
    }
}