package printcalc;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Run as Java Application: checks that Java can open printcalc.db and read its tables.
public class ConnectionTest {
    public static void main(String[] args) throws SQLException {
        File file = new File("printcalc.db");
        if (!file.exists()) {
            System.out.println("FAIL: printcalc.db not found. Run PrintCalc once first.");
            return;
        }
        try (Connection db = DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
             Statement st = db.createStatement();
             ResultSet tables = st.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")) {
            System.out.println("Connected to " + file.getAbsolutePath());
            int count = 0;
            while (tables.next()) {
                System.out.println("  table: " + tables.getString(1));
                count++;
            }
            System.out.println(count == 4 ? "PASS: 4 tables found" : "FAIL: expected 4 tables, found " + count);
        }
    }
}
