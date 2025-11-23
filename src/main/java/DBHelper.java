import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class DBHelper {
    private final String url;

    public DBHelper(String dbFilePath) {
        this.url = "jdbc:sqlite:" + dbFilePath;
        init();
    }

    private void init() {
        try (Connection c = DriverManager.getConnection(url);
             Statement st = c.createStatement()) {

            st.executeUpdate("PRAGMA foreign_keys = ON;");

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS customers (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    pin_hash TEXT
                );
            """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS accounts (
                    account_no TEXT PRIMARY KEY,
                    customer_id TEXT NOT NULL,
                    type TEXT,
                    balance REAL,
                    FOREIGN KEY(customer_id) REFERENCES customers(id) ON DELETE CASCADE
                );
            """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    account_no TEXT,
                    customer_id TEXT,
                    type TEXT,
                    amount REAL,
                    time INTEGER,
                    FOREIGN KEY(account_no) REFERENCES accounts(account_no) ON DELETE CASCADE
                );
            """);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void upsertCustomer(String id, String name, String pinHash) throws SQLException {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("""
                INSERT INTO customers (id, name, pin_hash)
                VALUES (?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    name = excluded.name,
                    pin_hash = excluded.pin_hash;
            """)) {
            ps.setString(1, id);
            ps.setString(2, name);
            ps.setString(3, pinHash);
            ps.executeUpdate();
        }
    }

    public Optional<String> getPinHash(String customerId) {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("SELECT pin_hash FROM customers WHERE id = ?")) {

            ps.setString(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(rs.getString("pin_hash"));
                }
            }
        } catch (SQLException ignored) {}
        return Optional.empty();
    }

    public Map<String, String> loadAllCustomers() {
        Map<String, String> out = new LinkedHashMap<>();

        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("SELECT id, name FROM customers ORDER BY id");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                out.put(rs.getString("id"), rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    public Map<String, Double> loadAccountsForCustomer(String custId) {
        Map<String, Double> out = new LinkedHashMap<>();

        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement(
                     "SELECT account_no, balance FROM accounts WHERE customer_id = ?")) {

            ps.setString(1, custId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getString("account_no"), rs.getDouble("balance"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    public void upsertAccount(String accNo, String custId, String type, double balance) throws SQLException {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("""
                INSERT INTO accounts (account_no, customer_id, type, balance)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(account_no) DO UPDATE SET
                    customer_id = excluded.customer_id,
                    type = excluded.type,
                    balance = excluded.balance;
            """)) {

            ps.setString(1, accNo);
            ps.setString(2, custId);
            ps.setString(3, type);
            ps.setDouble(4, balance);
            ps.executeUpdate();
        }
    }

    public void insertTransaction(String accNo, String custId, String type, double amount) throws SQLException {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("""
                INSERT INTO transactions (account_no, customer_id, type, amount, time)
                VALUES (?, ?, ?, ?, ?)
            """)) {
            ps.setString(1, accNo);
            ps.setString(2, custId);
            ps.setString(3, type);
            ps.setDouble(4, amount);
            ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public void deleteCustomer(String custId) throws SQLException {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("DELETE FROM customers WHERE id = ?")) {

            ps.setString(1, custId);
            ps.executeUpdate();
        }
    }

    public void deleteAccount(String accNo) throws SQLException {
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement ps = c.prepareStatement("DELETE FROM accounts WHERE account_no = ?")) {

            ps.setString(1, accNo);
            ps.executeUpdate();
        }
    }
}
