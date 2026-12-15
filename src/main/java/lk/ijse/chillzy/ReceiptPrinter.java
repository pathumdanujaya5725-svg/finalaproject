package lk.ijse.chillzy;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;

public class ReceiptPrinter {

    private static final String SHOP_NAME = "chillzy";
    private static final String SHOP_ADDRESS = "Main Street, Elpitiya";
    private static final String RECEIPT_DIR = "receipts";
    private static final String TEMPLATE = "/reports/receipt.jasper";

    // Receipt item row
    public static class ReceiptItem {
        private final String productName;
        private final String qty;
        private final String unitPrice;
        private final String lineTotal;

        public ReceiptItem(String productName, String qty, String unitPrice, String lineTotal) {
            this.productName = productName;
            this.qty = qty;
            this.unitPrice = unitPrice;
            this.lineTotal = lineTotal;
        }

        public String getProductName() { return productName; }
        public String getQty() { return qty; }
        public String getUnitPrice() { return unitPrice; }
        public String getLineTotal() { return lineTotal; }
    }

    // tendered = customer gave, change = overpayment amount (receipt එකේ පමණයි, database එකේ save වෙන්නේ නැහැ)
    public static File printReceipt(int orderId, double tendered, double change)
            throws SQLException, JRException, IOException {
        Map<String, Object> params = new HashMap<>();
        List<ReceiptItem> items = new ArrayList<>();

        String customer = "Walk-in";
        String orderDate = "";
        double total = 0;
        String invoiceNo = "INV-" + orderId;

        // 1. Order + customer
        String orderSql = "SELECT o.total, o.order_date, c.name FROM orders o "
                + "LEFT JOIN customers c ON c.customer_id = o.customer_id WHERE o.order_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(orderSql)) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Order not found: " + orderId);
                }
                total = rs.getDouble(1);
                orderDate = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(rs.getTimestamp(2));
                String name = rs.getString(3);
                if (name != null) {
                    customer = name;
                }
            }
        }

        // 2. Order items
        String itemSql = "SELECT p.name, oi.quantity, oi.unit_price, oi.quantity * oi.unit_price "
                + "FROM order_items oi JOIN products p ON p.product_id = oi.product_id "
                + "WHERE oi.order_id = ? ORDER BY oi.order_item_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(itemSql)) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    items.add(new ReceiptItem(
                            rs.getString(1),
                            String.valueOf(rs.getInt(2)),
                            String.format("%,.2f", rs.getDouble(3)),
                            String.format("%,.2f", rs.getDouble(4))));
                }
            }
        }

        // 3. Payments: database එකේ ඇති මුළු ගෙවීම් සහ payment method
        double paid = 0;
        String method = "-";
        String paySql = "SELECT COALESCE(SUM(amount), 0), MAX(payment_method) FROM payments WHERE order_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(paySql)) {
            pst.setInt(1, orderId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    paid = rs.getDouble(1);
                    String m = rs.getString(2);
                    if (m != null) {
                        method = m;
                    }
                }
            }
        }

        double balance = Math.max(0, total - paid);
        boolean overpaid = change > 0.005;

        // 4. Template parameters (names must match receipt.jrxml)
        params.put("shopName", SHOP_NAME);
        params.put("shopAddress", SHOP_ADDRESS);
        params.put("invoiceNo", invoiceNo);
        params.put("orderDate", orderDate);
        params.put("customerName", customer);
        params.put("total", String.format("%,.2f", total));
        params.put("paid", String.format("%,.2f", paid));
        params.put("tendered", String.format("%,.2f", tendered));
        // Overpaid නම් Balance row එකේ change පෙන්වනවා, නැත්නම් සාමාන්‍ය balance එක
        params.put("balanceLabel", "Balance");
        params.put("balanceValue", String.format("%,.2f", overpaid ? change : balance));
        params.put("paymentMethod", method);

        // 5. Compiled template load කරලා PDF generate කරනවා
        JasperReport report;
        try (InputStream in = ReceiptPrinter.class.getResourceAsStream(TEMPLATE)) {
            if (in == null) {
                throw new JRException("Receipt template not found: " + TEMPLATE);
            }
            report = (JasperReport) JRLoader.loadObject(in);
        }

        JasperPrint print = JasperFillManager.fillReport(report, params,
                new JRBeanCollectionDataSource(items));

        File dir = new File(RECEIPT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File pdf = new File(dir, "receipt_" + invoiceNo + ".pdf");

        JRPdfExporter exporter = new JRPdfExporter();
        exporter.setExporterInput(new SimpleExporterInput(print));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(pdf));
        exporter.setConfiguration(new SimplePdfExporterConfiguration());
        exporter.exportReport();

        return pdf;
    }

    // PDF එක default PDF viewer එකෙන් open කරනවා
    public static void openPdf(File pdf) {
        try {
            if (Desktop.isDesktopSupported() && pdf.exists()) {
                Desktop.getDesktop().open(pdf);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}