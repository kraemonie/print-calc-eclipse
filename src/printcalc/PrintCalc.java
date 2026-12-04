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

    public PrintCalc() { this("printcalc.db"); }

    public PrintCalc(String databasePath) {
        try {
            db = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
            try (Statement s = db.createStatement()) {
                s.execute("CREATE TABLE IF NOT EXISTS paper (type TEXT PRIMARY KEY, count INTEGER NOT NULL)");
                s.execute("INSERT OR IGNORE INTO paper VALUES ('Short', 500), ('A4', 500), ('Long', 500)");
                s.execute("CREATE TABLE IF NOT EXISTS sales (id INTEGER PRIMARY KEY, date TEXT, time TEXT, "
                        + "service TEXT, paper TEXT, pages TEXT, total TEXT)");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open database " + databasePath + ": " + e.getMessage(), e);
        }
    }

    private static String paperType(String type) {
        return type.equals("Short") || type.equals("A4") ? type : "Long";
    }

    private void changePaper(String type, int change) throws SQLException {
        try (PreparedStatement u = db.prepareStatement("UPDATE paper SET count = count + ? WHERE type = ?")) {
            u.setInt(1, change);
            u.setString(2, paperType(type));
            u.executeUpdate();
        }
    }

    private void insertSale(String date, String time, String[] item) throws SQLException {
        try (PreparedStatement p = db.prepareStatement("INSERT INTO sales (date, time, service, paper, pages, total) "
                + "VALUES (?, ?, ?, ?, ?, ?)")) {
            p.setString(1, date);
            p.setString(2, time);
            p.setString(3, item[0]);
            p.setString(4, item[1]);
            p.setString(5, item[2]);
            p.setString(6, item[3]);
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
        try (PreparedStatement q = db.prepareStatement("SELECT count FROM paper WHERE type = ?")) {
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

    public String[] addOrderItem(int service, int paper, int pages) {
        if (pages <= 0) throw new IllegalArgumentException("Enter a valid number of pages!");
        PrintService selectedService = serviceAt(service);
        String serviceName = selectedService.getName();
        String paperName = new String[] { "Short", "A4", "Long" }[paper];
        if (!hasPaper(paperName, pages)) throw new IllegalArgumentException(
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
    public boolean isOrderEmpty() { return currentOrder.isEmpty(); }
    public List<String[]> orderItems() { return snapshot(currentOrder); }
    public List<String[]> sales() {
        List<String[]> rows = new ArrayList<>();
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery("SELECT date, time, service, paper, pages, total FROM sales ORDER BY id")) {
            while (r.next()) {
                rows.add(new String[] { r.getString(1), r.getString(2), r.getString(3),
                        r.getString(4), r.getString(5), r.getString(6) });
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
        if (cash < total) throw new IllegalArgumentException(
                "Insufficient cash! (Total: Php " + String.format("%.2f", total) + ")");
        for (String[] item : currentOrder) {
            if (!hasPaper(item[1], Integer.parseInt(item[2]))) throw new IllegalArgumentException(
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
                    writer.println(String.join(",", sale));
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
