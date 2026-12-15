package lk.ijse.chillzy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Product screen එකේ search සහ filter logic (parameterized SQL)
public final class ProductSearch {

    private ProductSearch() {}

    // UI එකෙන් එන filter values
    public static class Criteria {
        public String text;        // name හෝ barcode
        public Integer categoryId; // null = all
        public String gender;      // null/blank = all
        public String size;        // උදා: "M"
        public String color;       // උදා: "black"
        public Double minPrice;    // null = no lower limit
        public Double maxPrice;    // null = no upper limit
    }

    // Table එකට යන row එක
    public static class Row {
        public final int id;
        public final String name;
        public final int categoryId;
        public final String category;
        public final String gender;
        public final String sizes;
        public final String colors;
        public final double price;
        public final String barcode;
        public final String availability;

        public Row(int id, String name, int categoryId, String category, String gender,
                   String sizes, String colors, double price, String barcode, String availability) {
            this.id = id;
            this.name = name;
            this.categoryId = categoryId;
            this.category = category;
            this.gender = gender;
            this.sizes = sizes;
            this.colors = colors;
            this.price = price;
            this.barcode = barcode;
            this.availability = availability;
        }
    }

    public static List<Row> search(Criteria c) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.product_id, p.name, p.category_id, c.name, p.gender, p.size, p.color, "
                + "p.price, p.barcode, p.availability "
                + "FROM products p JOIN categories c ON c.category_id = p.category_id WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (notBlank(c.text)) {
            sql.append(" AND (p.name LIKE ? OR p.barcode LIKE ?)");
            String like = "%" + c.text.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (c.categoryId != null) {
            sql.append(" AND p.category_id = ?");
            params.add(c.categoryId);
        }
        if (notBlank(c.gender)) {
            sql.append(" AND p.gender = ?");
            params.add(c.gender.trim());
        }
        // Sizes/colors comma-separated ලෙස store වෙනවා (උදා: "S,M,L")
        if (notBlank(c.size)) {
            sql.append(" AND CONCAT(',', p.size, ',') LIKE ?");
            params.add("%," + c.size.trim() + ",%");
        }
        if (notBlank(c.color)) {
            sql.append(" AND CONCAT(',', LOWER(p.color), ',') LIKE ?");
            params.add("%," + c.color.trim().toLowerCase() + ",%");
        }
        if (c.minPrice != null) {
            sql.append(" AND p.price >= ?");
            params.add(c.minPrice);
        }
        if (c.maxPrice != null) {
            sql.append(" AND p.price <= ?");
            params.add(c.maxPrice);
        }
        sql.append(" ORDER BY p.product_id");

        List<Row> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                pst.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Row(
                            rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4),
                            nz(rs.getString(5)), nz(rs.getString(6)), nz(rs.getString(7)),
                            rs.getDouble(8), nz(rs.getString(9)), nz(rs.getString(10))));
                }
            }
        }
        return rows;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}