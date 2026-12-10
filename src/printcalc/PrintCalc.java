package printcalc;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Application entry point, state, and business rules. Design is in PrintCalcUI. */
public class PrintCalc {
    public enum Role { ADMIN, CASHIER, INVALID }
    public record Payment(String date, String time, double total, double cash, double change) {}
    // ABSTRACTION: all printing services share this contract and cost calculation.
    public static abstract class PrintService {
        // ENCAPSULATION: the service name is private and cannot be changed after construction.
        private final String name;

        protected PrintService(String name) { this.name = name; }
        public final String getName() { return name; }
        public abstract double pricePerPage(int paper);

        public final double costForPages(int paper, int pages) {
            if (pages <= 0) throw new IllegalArgumentException("Enter a valid number of pages!");
            return pricePerPage(paper) * pages;
        }

        protected final double paperPrice(int paper, double shortPrice, double a4Price, double longPrice) {
            switch (paper) {
                case 0: return shortPrice;
                case 1: return a4Price;
                case 2: return longPrice;
                default: throw new IllegalArgumentException("Choose a valid paper size!");
            }
        }
    }

    // INHERITANCE: concrete services inherit naming, validation, and cost calculation.
    public static final class BlackWhitePrinting extends PrintService {
        public BlackWhitePrinting() { super("Print B&W"); }
        @Override
        public double pricePerPage(int paper) { return paperPrice(paper, 3, 5, 7); }
    }

    public static final class ColorPrinting extends PrintService {
        public ColorPrinting() { super("Print Color"); }
        @Override
        public double pricePerPage(int paper) { return paperPrice(paper, 5, 7, 10); }
    }

    public static final class BlackWhiteXerox extends PrintService {
        public BlackWhiteXerox() { super("Xerox B&W"); }
        @Override
        public double pricePerPage(int paper) { return paperPrice(paper, 2, 3, 5); }
    }

    public static final class ColorXerox extends PrintService {
        public ColorXerox() { super("Xerox Color"); }
        @Override
        public double pricePerPage(int paper) { return paperPrice(paper, 5, 6, 8); }
    }

    // POLYMORPHISM: callers use PrintService; Java chooses each overridden price method.
    private static final PrintService[] SERVICES = {
        new BlackWhitePrinting(), new ColorPrinting(), new BlackWhiteXerox(), new ColorXerox()
    };

    private static PrintService serviceAt(int index) {
        if (index < 0 || index >= SERVICES.length) throw new IllegalArgumentException("Choose a valid service!");
        return SERVICES[index];
    }

    // ENCAPSULATION: stock, orders, and sales can only change through backend operations.
    // Stock and sales are stored in SQLite; the current order stays in memory until payment.
    private final Connection db;
    private final List<String[]> currentOrder = new ArrayList<>();

    public PrintCalc() { this(defaultDatabasePath()); }

    // The database sits in the project folder (the parent of bin), whatever folder the app was started from.
    private static String defaultDatabasePath() {
        try {
            Path bin = Path.of(PrintCalc.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return bin.getParent().resolve("printcalc.db").toString();
        } catch (Exception e) {
            return "printcalc.db";
        }
    }

    public PrintCalc(String databasePath) {
        try {
            db = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
            createSchema();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open database " + databasePath + ": " + e.getMessage(), e);
        }
    }

    // Normalized (3NF) schema: services and paper sizes are lookup tables; sales refer to them by id.
    private void createSchema() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("CREATE TABLE IF NOT EXISTS paper_size (id INTEGER PRIMARY KEY, name TEXT UNIQUE NOT NULL)");
            s.execute("INSERT OR IGNORE INTO paper_size (id, name) VALUES (1, 'Short'), (2, 'A4'), (3, 'Long')");
            s.execute("CREATE TABLE IF NOT EXISTS paper_stock (paper_size_id INTEGER PRIMARY KEY "
                    + "REFERENCES paper_size(id), count INTEGER NOT NULL CHECK (count >= 0))");
            s.execute("INSERT OR IGNORE INTO paper_stock (paper_size_id, count) VALUES (1, 500), (2, 500), (3, 500)");
            s.execute("CREATE TABLE IF NOT EXISTS service (id INTEGER PRIMARY KEY, name TEXT UNIQUE NOT NULL)");
            s.execute("INSERT OR IGNORE INTO service (id, name) VALUES (1, 'Print B&W'), (2, 'Print Color'), "
                    + "(3, 'Xerox B&W'), (4, 'Xerox Color')");
            s.execute("CREATE TABLE IF NOT EXISTS sale (id INTEGER PRIMARY KEY, sold_on TEXT NOT NULL, "
                    + "sold_at TEXT NOT NULL, service_id INTEGER NOT NULL REFERENCES service(id), "
                    + "paper_size_id INTEGER NOT NULL REFERENCES paper_size(id), "
                    + "pages INTEGER NOT NULL CHECK (pages > 0), total REAL NOT NULL)");
        }
        migrateFirstSchema();
    }

    // One-time upgrade from the first version's flat "paper" and "sales" tables. Runs in one transaction.
    private void migrateFirstSchema() throws SQLException {
        if (!tableExists("paper") && !tableExists("sales")) return;
        db.setAutoCommit(false);
        try (Statement s = db.createStatement()) {
            if (tableExists("paper")) {
                s.execute("INSERT OR REPLACE INTO paper_stock (paper_size_id, count) "
                        + "SELECT ps.id, p.count FROM paper p JOIN paper_size ps ON ps.name = p.type");
                s.execute("DROP TABLE paper");
            }
            if (tableExists("sales")) {
                int oldRows = count(s, "SELECT COUNT(*) FROM sales");
                s.execute("INSERT INTO sale (sold_on, sold_at, service_id, paper_size_id, pages, total) "
                        + "SELECT o.date, o.time, sv.id, ps.id, CAST(o.pages AS INTEGER), CAST(o.total AS REAL) "
                        + "FROM sales o JOIN service sv ON sv.name = o.service JOIN paper_size ps ON ps.name = o.paper");
                if (count(s, "SELECT COUNT(*) FROM sale") != oldRows) {
                    throw new SQLException("Sales migration would lose rows; upgrade stopped");
                }
                s.execute("DROP TABLE sales");
            }
            db.commit();
        } catch (SQLException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private boolean tableExists(String name) throws SQLException {
        try (PreparedStatement p = db.prepareStatement("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            p.setString(1, name);
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        }
    }

    private static int count(Statement s, String sql) throws SQLException {
        try (ResultSet r = s.executeQuery(sql)) { r.next(); return r.getInt(1); }
    }

    private static String paperType(String type) {
        return type.equals("Short") || type.equals("A4") ? type : "Long";
    }

    private void changePaper(String type, int change) throws SQLException {
        try (PreparedStatement u = db.prepareStatement("UPDATE paper_stock SET count = count + ? "
                + "WHERE paper_size_id = (SELECT id FROM paper_size WHERE name = ?)")) {
            u.setInt(1, change);
            u.setString(2, paperType(type));
            u.executeUpdate();
        }
    }

    private void insertSale(String date, String time, String[] item) throws SQLException {
        try (PreparedStatement p = db.prepareStatement("INSERT INTO sale (sold_on, sold_at, service_id, "
                + "paper_size_id, pages, total) VALUES (?, ?, (SELECT id FROM service WHERE name = ?), "
                + "(SELECT id FROM paper_size WHERE name = ?), ?, ?)")) {
            p.setString(1, date);
            p.setString(2, time);
            p.setString(3, item[0]);
            p.setString(4, item[1]);
            p.setInt(5, Integer.parseInt(item[2]));
            p.setDouble(6, Double.parseDouble(item[3]));
            p.executeUpdate();
        }
    }

    private static IllegalStateException dbError(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }

    public Role authenticate(String username, String password) {
        if ("admin".equals(username) && "admin123".equals(password)) return Role.ADMIN;
        if ("cashier".equals(username) && "cashier123".equals(password)) return Role.CASHIER;
        return Role.INVALID;
    }

    public static double pricePerPage(int service, int paper) {
        return serviceAt(service).pricePerPage(paper);
    }

    public int getPaperCount(String type) {
        try (PreparedStatement q = db.prepareStatement("SELECT ps.count FROM paper_stock ps "
                + "JOIN paper_size p ON p.id = ps.paper_size_id WHERE p.name = ?")) {
            q.setString(1, paperType(type));
            try (ResultSet r = q.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public boolean hasPaper(String type, int quantity) { return getPaperCount(type) >= quantity; }

    public void addPaper(String type, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Enter a valid quantity!");
        try {
            changePaper(type, quantity);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Sheets of one paper size already in the current order. */
    private int sheetsInOrder(String paperName) {
        int total = 0;
        for (String[] item : currentOrder) if (item[1].equals(paperName)) total += Integer.parseInt(item[2]);
        return total;
    }

    public String[] addOrderItem(int service, int paper, int pages) {
        if (pages <= 0) throw new IllegalArgumentException("Enter a valid number of pages!");
        PrintService selectedService = serviceAt(service);
        String serviceName = selectedService.getName();
        String paperName = new String[] { "Short", "A4", "Long" }[paper];
        if (!hasPaper(paperName, sheetsInOrder(paperName) + pages)) throw new IllegalArgumentException(
                "Not enough " + paperName + " paper! (have " + getPaperCount(paperName) + ")");
        String[] item = { serviceName, paperName, String.valueOf(pages),
                String.format("%.2f", selectedService.costForPages(paper, pages)) };
        currentOrder.add(item);
        return item.clone();
    }

    public double orderTotal() {
        double total = 0;
        for (String[] item : currentOrder) total += Double.parseDouble(item[3]);
        return total;
    }

    public void clearOrder() { currentOrder.clear(); }

    public void removeOrderItem(int index) {
        if (index < 0 || index >= currentOrder.size()) throw new IllegalArgumentException("Select an item to remove!");
        currentOrder.remove(index);
    }

    /** Admin correction: set the exact sheet count for a paper size. */
    public void setPaperCount(String type, int count) {
        if (count < 0) throw new IllegalArgumentException("Stock cannot be negative!");
        try (PreparedStatement u = db.prepareStatement("UPDATE paper_stock SET count = ? "
                + "WHERE paper_size_id = (SELECT id FROM paper_size WHERE name = ?)")) {
            u.setInt(1, count);
            u.setString(2, paperType(type));
            u.executeUpdate();
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Admin correction: remove a sale record. Stock is not changed. */
    public void deleteSale(int saleId) {
        try (PreparedStatement d = db.prepareStatement("DELETE FROM sale WHERE id = ?")) {
            d.setInt(1, saleId);
            if (d.executeUpdate() == 0) throw new IllegalArgumentException("That sale no longer exists!");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
    public boolean isOrderEmpty() { return currentOrder.isEmpty(); }
    public List<String[]> orderItems() { return snapshot(currentOrder); }
    public List<String[]> sales() {
        List<String[]> rows = new ArrayList<>();
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery("SELECT x.sold_on, x.sold_at, sv.name, p.name, x.pages, x.total, x.id "
                     + "FROM sale x JOIN service sv ON sv.id = x.service_id "
                     + "JOIN paper_size p ON p.id = x.paper_size_id ORDER BY x.id")) {
            while (r.next()) {
                // Index 6 is the sale id, used by deleteSale; the other columns keep their original order.
                rows.add(new String[] { r.getString(1), r.getString(2), r.getString(3), r.getString(4),
                        r.getString(5), String.format("%.2f", r.getDouble(6)), r.getString(7) });
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return rows;
    }

    private List<String[]> snapshot(List<String[]> source) {
        List<String[]> result = new ArrayList<>();
        for (String[] row : source) result.add(row.clone());
        return result;
    }

    /** Record payment; retain the current items until the UI closes the receipt. */
    public Payment checkout(double cash) {
        if (currentOrder.isEmpty()) throw new IllegalArgumentException("No items in order!");
        double total = orderTotal();
        if (!Double.isFinite(cash)) throw new IllegalArgumentException("Enter a valid cash amount!");
        if (cash < total) throw new IllegalArgumentException(
                "Insufficient cash! (Total: Php " + String.format("%.2f", total) + ")");
        for (String[] item : currentOrder) {
            if (!hasPaper(item[1], sheetsInOrder(item[1]))) throw new IllegalArgumentException(
                    "Not enough " + item[1] + " paper for \"" + item[0] + "\"!");
        }
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
        String date = LocalDate.now().toString();
        // One transaction: either every item is paid and recorded, or none is.
        try {
            db.setAutoCommit(false);
            try {
                for (String[] item : currentOrder) {
                    changePaper(item[1], -Integer.parseInt(item[2]));
                    insertSale(date, time, item);
                }
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            } finally {
                db.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return new Payment(date, time, total, cash, cash - total);
    }

    public String saveDailyReport() throws IOException {
        String today = LocalDate.now().toString();
        String filename = "sales_" + today + ".csv";
        int count = 0;
        double total = 0;
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(Path.of(filename)))) {
            writer.println("Date,Time,Service,Paper Type,Quantity,Total Price");
            for (String[] sale : sales()) {
                if (sale[0].equals(today)) {
                    // Index 6 is the sale id; the report keeps only the 6 header columns.
                    writer.println(String.join(",", java.util.Arrays.copyOf(sale, 6)));
                    count++;
                    total += Double.parseDouble(sale[5]);
                }
            }
            writer.println();
            writer.println("Total Transactions," + count);
            writer.println("Grand Total," + String.format("%.2f", total));
            if (writer.checkError()) throw new IOException("Could not write " + filename);
        }
        return "Saved " + filename + " (" + count + " transactions, Php " + String.format("%.2f", total) + ")";
    }
    public static void main(String[] args) {
        PrintCalcUI.launch(new PrintCalc());
    }
}
