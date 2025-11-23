import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/**
 * BankingApp - Dark Glassmorphism UI (Swing pseudo-glass)
 *
 * - File-mode persistence (banking_data.ser)
 * - Dark frosted panels, neon accents, high-contrast text
 * - Compatible with Java 17+
 */
public class BankingApp {

    // ---- Persistence mode (file mode)
    private static final boolean USE_DB = false;
    private static final String DATA_FILE = "banking_data.ser";

    // ---- Data structures
    private Map<String, Customer> customers = new LinkedHashMap<>();
    private Map<String, Account> accounts = new LinkedHashMap<>();
    private int customerCount = 0;
    private int accountCount = 0;
    private PriorityQueue<Integer> availableCustomerIds = new PriorityQueue<>();
    private PriorityQueue<Integer> availableAccountIds = new PriorityQueue<>();

    // ---- Swing components
    private JFrame frame;
    private JTextArea logArea;
    private JTextArea dashboardArea;
    private JTextField searchField;
    private String loggedInCustomerId = null;

    // Constructor
    public BankingApp() {
        loadData();
        SwingUtilities.invokeLater(this::initUI);
        SwingUtilities.invokeLater(this::showLoginDialogIfNeeded);
    }

    // ----------------------- UI Initialization -----------------------
    private void initUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        frame = new JFrame("Bank Management System");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1200, 780);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout(12, 12));
        frame.getRootPane().setBorder(new EmptyBorder(10, 10, 10, 10));

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                int r = JOptionPane.showConfirmDialog(frame, "Save changes and exit?", "Exit", JOptionPane.YES_NO_CANCEL_OPTION);
                if (r == JOptionPane.YES_OPTION) {
                    saveData();
                    System.exit(0);
                } else if (r == JOptionPane.NO_OPTION) {
                    System.exit(0);
                }
            }
        });

        // dark background panel with subtle gradient
        JPanel background = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                int w = getWidth(), h = getHeight();
                Color c1 = new Color(12, 13, 15); // very dark top
                Color c2 = new Color(22, 26, 32); // slightly lighter bottom
                GradientPaint gp = new GradientPaint(0, 0, c1, 0, h, c2);
                g2.setPaint(gp);
                g2.fillRect(0, 0, w, h);
                // subtle vignette
                g2.setPaint(new GradientPaint(w/2f, 0, new Color(0,0,0,0), w/2f, h, new Color(0,0,0,80)));
                g2.fillRect(0, 0, w, h);
                g2.dispose();
            }
        };
        background.setLayout(new BorderLayout(12, 12));
        background.setOpaque(true);

        // Top panel: Title + action buttons (dark glass)
        GlassPanel topPanel = new GlassPanel(12, new Color(30, 30, 35, 160));
        topPanel.setLayout(new BorderLayout(10, 10));
        topPanel.setPreferredSize(new Dimension(100, 70));
        JLabel title = new JLabel("Bank Management System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(new Color(220, 230, 240));
        topPanel.add(title, BorderLayout.WEST);

        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        topButtons.setOpaque(false);

        GlowButton exportCsv = new GlowButton("Export CSV");
        exportCsv.addActionListener(e -> handleExportCSV());
        GlowButton exportPdf = new GlowButton("Export PDF");
        exportPdf.addActionListener(e -> handleExportPDF());
        GlowButton closeAcc = new GlowButton("Close Account");
        closeAcc.addActionListener(e -> handleCloseAccount());
        GlowButton delCust = new GlowButton("Delete Customer");
        delCust.addActionListener(e -> handleDeleteCustomer());
        GlowButton saveNow = new GlowButton("Save Now");
        saveNow.addActionListener(e -> { saveData(); JOptionPane.showMessageDialog(frame, "Saved."); });

        topButtons.add(exportCsv);
        topButtons.add(exportPdf);
        topButtons.add(closeAcc);
        topButtons.add(delCust);
        topButtons.add(saveNow);

        topPanel.add(topButtons, BorderLayout.EAST);
        background.add(topPanel, BorderLayout.NORTH);

        // Center content
        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);

        // Left column: controls + log inside dark glass card
        GlassPanel leftCard = new GlassPanel(14, new Color(25, 28, 32, 170));
        leftCard.setLayout(new BorderLayout(10, 10));

        JPanel controls = new JPanel(new GridLayout(3, 2, 10, 10));
        controls.setOpaque(false);
        GlowButton createBtn = new GlowButton("Create Account");
        createBtn.setFont(createBtn.getFont().deriveFont(Font.BOLD, 13f));
        createBtn.addActionListener(e -> { createAccount(); updateDashboard(); });

        GlowButton depositBtn = new GlowButton("Deposit");
        depositBtn.addActionListener(e -> { deposit(); updateDashboard(); });

        GlowButton withdrawBtn = new GlowButton("Withdraw");
        withdrawBtn.addActionListener(e -> { withdraw(); updateDashboard(); });

        GlowButton transferBtn = new GlowButton("Transfer");
        transferBtn.addActionListener(e -> { transfer(); updateDashboard(); });

        GlowButton exchangeBtn = new GlowButton("Exchange");
        exchangeBtn.addActionListener(e -> exchangeCurrency());

        GlowButton interestBtn = new GlowButton("Interest");
        interestBtn.addActionListener(e -> calculateInterest());

        controls.add(createBtn);
        controls.add(depositBtn);
        controls.add(withdrawBtn);
        controls.add(transferBtn);
        controls.add(exchangeBtn);
        controls.add(interestBtn);

        leftCard.add(controls, BorderLayout.NORTH);

        // Transaction log area - inside its own frosted subpanel
        GlassPanel logPanel = new GlassPanel(10, new Color(18, 20, 24, 150));
        logPanel.setLayout(new BorderLayout(6, 6));
        logArea = new JTextArea();
        logArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setOpaque(false);
        logArea.setForeground(new Color(200, 210, 220));
        logArea.setBorder(new EmptyBorder(8,8,8,8));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setOpaque(false);
        logScroll.getViewport().setOpaque(false);
        logScroll.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70,80,95,120)), "Transaction Log"));
        logPanel.add(logScroll, BorderLayout.CENTER);

        leftCard.add(logPanel, BorderLayout.CENTER);

        // Right column: dashboard
        GlassPanel rightCard = new GlassPanel(14, new Color(20, 22, 26, 160));
        rightCard.setLayout(new BorderLayout(8, 8));

        // Search area
        JPanel searchRow = new JPanel(new BorderLayout(8, 8));
        searchRow.setOpaque(false);
        searchField = new JTextField();
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setBackground(new Color(30,30,34));
        searchField.setForeground(new Color(220,225,230));
        searchField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(60,70,85)), BorderFactory.createEmptyBorder(6,8,6,8)));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateDashboard(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateDashboard(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateDashboard(); }
        });

        JPanel rightTopBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightTopBtns.setOpaque(false);
        GlowButton viewStatement = new GlowButton("View Statement");
        viewStatement.addActionListener(e -> viewStatement());
        GlowButton accHistory = new GlowButton("Account History");
        accHistory.addActionListener(e -> viewAccountHistory());
        rightTopBtns.add(viewStatement);
        rightTopBtns.add(accHistory);

        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(rightTopBtns, BorderLayout.EAST);

        rightCard.add(searchRow, BorderLayout.NORTH);

        dashboardArea = new JTextArea();
        dashboardArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        dashboardArea.setOpaque(false);
        dashboardArea.setForeground(new Color(210,220,230));
        dashboardArea.setEditable(false);
        JScrollPane dashScroll = new JScrollPane(dashboardArea);
        dashScroll.setOpaque(false);
        dashScroll.getViewport().setOpaque(false);
        dashScroll.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(70,80,95,120)), "Dashboard"));

        rightCard.add(dashScroll, BorderLayout.CENTER);

        center.add(leftCard);
        center.add(rightCard);

        background.add(center, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel tip = new JLabel("Tip: Use 'Save Now' to persist. Data stored in banking_data.ser");
        tip.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tip.setForeground(new Color(150,160,170));
        footer.add(tip, BorderLayout.WEST);
        background.add(footer, BorderLayout.SOUTH);

        frame.setContentPane(background);
        frame.setVisible(true);

        updateDashboard(); // initial population
    }

    // ----------------------- Business logic (same as before) -----------------------
    private void createAccount() {
        String name = JOptionPane.showInputDialog(frame, "Enter customer name:");
        if (name == null || name.trim().isEmpty()) return;

        String[] currencies = {"INR", "USD", "EUR", "GBP"};
        String currency = (String) JOptionPane.showInputDialog(frame, "Select currency:", "Currency",
                JOptionPane.QUESTION_MESSAGE, null, currencies, currencies[0]);
        if (currency == null) return;

        String balanceStr = JOptionPane.showInputDialog(frame, "Enter starting balance in " + currency + ":");
        if (balanceStr == null) return;

        double amount;
        try { amount = Double.parseDouble(balanceStr); } catch (NumberFormatException ex) { showError("Invalid amount"); return; }
        if (amount <= 0) { showError("Amount must be positive"); return; }

        double inINR = amount * getForexRate(currency);
        if (inINR < 500) { showError("Minimum starting balance in INR must be ₹500"); return; }

        String[] types = {"Savings", "Current"};
        int t = JOptionPane.showOptionDialog(frame, "Select account type:", "Type",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, types, types[0]);
        if (t == JOptionPane.CLOSED_OPTION) return;

        String pin = JOptionPane.showInputDialog(frame, "Set a 4-6 digit PIN for this customer (optional):");
        if (pin != null && !pin.isEmpty() && !pin.matches("\\d{4,6}")) {
            showError("PIN must be 4-6 digits or left empty.");
            return;
        }

        int cid = !availableCustomerIds.isEmpty() ? availableCustomerIds.poll() : ++customerCount;
        int aid = !availableAccountIds.isEmpty() ? availableAccountIds.poll() : ++accountCount;
        String custId = String.format("C%04d", cid);
        String accId = String.format("AC%04d", aid);

        Customer c = new Customer(custId, name);
        Account acc = (t == 0) ? new SavingsAccount(accId, custId, inINR) : new CurrentAccount(accId, custId, inINR);
        c.addAccount(acc);
        c.addTransaction(new Transaction(custId, accId, "Account Created", inINR));

        customers.put(custId, c);
        accounts.put(accId, acc);

        log(String.format("Created %s for %s (%s) with ₹%,.2f", accId, name, custId, inINR));
        JOptionPane.showMessageDialog(frame, "Created customer " + custId + " with account " + accId + ". (PIN optional in file mode)");
    }

    private double getForexRate(String code) {
        switch (code) {
            case "USD": return 87.53;
            case "EUR": return 102.41;
            case "GBP": return 118.21;
            default: return 1.0;
        }
    }

    private void deposit() {
        String acc = JOptionPane.showInputDialog(frame, "Enter account number:");
        if (acc == null || !accounts.containsKey(acc)) { showError("Account not found"); return; }
        String s = JOptionPane.showInputDialog(frame, "Enter amount to deposit:");
        if (s == null) return;
        double amt;
        try { amt = Double.parseDouble(s); } catch (NumberFormatException ex) { showError("Invalid amount"); return; }
        if (amt <= 0) { showError("Amount must be positive"); return; }
        Account a = accounts.get(acc);
        a.deposit(amt);
        Customer c = customers.get(a.getCustomerId());
        c.addTransaction(new Transaction(c.getId(), acc, "Deposit", amt));
        log(String.format("Deposited ₹%,.2f to %s", amt, acc));
    }

    private void withdraw() {
        String acc = JOptionPane.showInputDialog(frame, "Enter account number:");
        if (acc == null || !accounts.containsKey(acc)) { showError("Account not found"); return; }
        String s = JOptionPane.showInputDialog(frame, "Enter amount to withdraw:");
        if (s == null) return;
        double amt;
        try { amt = Double.parseDouble(s); } catch (NumberFormatException ex) { showError("Invalid amount"); return; }
        if (amt <= 0) { showError("Amount must be positive"); return; }
        Account a = accounts.get(acc);
        if (a.withdraw(amt)) {
            Customer c = customers.get(a.getCustomerId());
            c.addTransaction(new Transaction(c.getId(), acc, "Withdraw", amt));
            log(String.format("Withdrawn ₹%,.2f from %s", amt, acc));
        } else {
            log("Insufficient balance in account " + acc);
        }
    }

    private void transfer() {
        String fromAcc = JOptionPane.showInputDialog(frame, "Enter From account number:");
        String toAcc = JOptionPane.showInputDialog(frame, "Enter To account number:");
        if (fromAcc == null || toAcc == null || !accounts.containsKey(fromAcc) || !accounts.containsKey(toAcc)) {
            showError("One or both accounts not found"); return;
        }
        String s = JOptionPane.showInputDialog(frame, "Enter transfer amount:");
        if (s == null) return;
        double amt;
        try { amt = Double.parseDouble(s); } catch (NumberFormatException ex) { showError("Invalid amount"); return; }
        if (amt <= 0) { showError("Amount must be positive"); return; }
        Account from = accounts.get(fromAcc);
        Account to = accounts.get(toAcc);
        if (from.withdraw(amt)) {
            to.deposit(amt);
            customers.get(from.getCustomerId()).addTransaction(new Transaction(from.getCustomerId(), fromAcc, "Transfer Out to " + toAcc, amt));
            customers.get(to.getCustomerId()).addTransaction(new Transaction(to.getCustomerId(), toAcc, "Transfer In from " + fromAcc, amt));
            log(String.format("Transferred ₹%,.2f from %s to %s", amt, fromAcc, toAcc));
        } else {
            log("Transfer failed: insufficient balance");
        }
    }

    private void exchangeCurrency() {
        String[] cur = {"INR", "USD", "EUR", "GBP"};
        String from = (String) JOptionPane.showInputDialog(frame, "From:", "Exchange", JOptionPane.QUESTION_MESSAGE, null, cur, cur[0]);
        if (from == null) return;
        String to = (String) JOptionPane.showInputDialog(frame, "To:", "Exchange", JOptionPane.QUESTION_MESSAGE, null, cur, cur[1]);
        if (to == null) return;
        String s = JOptionPane.showInputDialog(frame, "Amount in " + from + ":");
        if (s == null) return;
        double amt;
        try { amt = Double.parseDouble(s); } catch (NumberFormatException ex) { showError("Invalid amount"); return; }
        double inINR = amt * getForexRate(from);
        double out = inINR / getForexRate(to);
        log(String.format("Exchanged %,.2f %s → %,.2f %s", amt, from, out, to));
    }

    private void calculateInterest() {
        String acc = JOptionPane.showInputDialog(frame, "Enter savings account number:");
        if (acc == null || !accounts.containsKey(acc)) { showError("Account not found"); return; }
        Account a = accounts.get(acc);
        if (!(a instanceof SavingsAccount)) {
            showError("Interest only for savings accounts"); return;
        }
        double interest = a.getBalance() * 0.05;
        log(String.format("Interest for %s: ₹%,.2f", acc, interest));
    }

    private void viewStatement() {
        String id = JOptionPane.showInputDialog(frame, "Enter customer ID:");
        if (id == null || !customers.containsKey(id)) { showError("Customer not found"); return; }
        Customer c = customers.get(id);
        log(String.format("--- Statement for %s (%s) ---", id, c.getName()));
        if (c.getTransactions().isEmpty()) {
            log("No transactions found.");
        } else {
            for (Transaction t : c.getTransactions()) {
                log(String.format("%s | %s | ₹%,.2f", t.getDate(), t.getType(), t.getAmount()));
            }
        }
        log("----------------------------------");
    }

    private void viewAccountHistory() {
        String acc = JOptionPane.showInputDialog(frame, "Enter account number:");
        if (acc == null || !accounts.containsKey(acc)) { showError("Account not found"); return; }
        Account a = accounts.get(acc);
        log(String.format("--- History %s ---", acc));
        if (a.getTransactions().isEmpty()) log("No transactions");
        for (Transaction t : a.getTransactions()) log(String.format("%s | %s | ₹%,.2f", t.getDate(), t.getType(), t.getAmount()));
        log(String.format("Balance: ₹%,.2f", a.getBalance()));
        log("----------------------------------");
    }

    // Close account & delete customer & export functions
    private void handleCloseAccount() {
        String acc = JOptionPane.showInputDialog(frame, "Enter account number to close:");
        if (acc == null || !accounts.containsKey(acc)) { showError("Account not found"); return; }
        Account a = accounts.get(acc);
        if (a.getBalance() > 0) { showError("Account balance must be zero before closing"); return; }
        int confirm = JOptionPane.showConfirmDialog(frame, "Close account " + acc + " ? This cannot be undone.", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        Customer c = customers.get(a.getCustomerId());
        c.getAccounts().remove(a);
        accounts.remove(acc);
        availableAccountIds.offer(Integer.parseInt(acc.substring(2)));
        if (c.getAccounts().isEmpty()) {
            customers.remove(c.getId());
            availableCustomerIds.offer(Integer.parseInt(c.getId().substring(1)));
            log("Account closed and customer removed: " + acc);
        } else {
            log("Account closed: " + acc);
        }
        updateDashboard();
    }

    private void handleDeleteCustomer() {
        String cid = JOptionPane.showInputDialog(frame, "Enter customer ID to delete:");
        if (cid == null || !customers.containsKey(cid)) { showError("Customer not found"); return; }
        int confirm = JOptionPane.showConfirmDialog(frame, "Delete customer " + cid + " and ALL accounts? This is irreversible.", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        Customer c = customers.get(cid);
        for (Account a : new ArrayList<>(c.getAccounts())) {
            accounts.remove(a.getAccountNumber());
            availableAccountIds.offer(Integer.parseInt(a.getAccountNumber().substring(2)));
        }
        customers.remove(cid);
        availableCustomerIds.offer(Integer.parseInt(cid.substring(1)));
        log("Deleted customer " + cid);
        updateDashboard();
    }

    private void handleExportCSV() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("bank_export.csv"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        List<String[]> rows = new ArrayList<>();
        String[] header = {"CustomerID", "CustomerName", "AccountNo", "Type", "Balance"};
        for (Customer c : customers.values()) {
            for (Account a : c.getAccounts()) {
                rows.add(new String[]{c.getId(), c.getName(), a.getAccountNumber(), a.getAccountType(), String.format("%.2f", a.getBalance())});
            }
        }
        try {
            ExportUtil.exportCSV(f, rows, header);
            JOptionPane.showMessageDialog(frame, "CSV exported to " + f.getAbsolutePath());
        } catch (Exception ex) { showError("Export failed: " + ex.getMessage()); }
    }

    private void handleExportPDF() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("bank_export.pdf"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        String[] header = {"CustomerID", "CustomerName", "AccountNo", "Type", "Balance"};
        List<String[]> rows = new ArrayList<>();
        for (Customer c : customers.values()) {
            for (Account a : c.getAccounts()) {
                rows.add(new String[]{c.getId(), c.getName(), a.getAccountNumber(), a.getAccountType(), String.format("%.2f", a.getBalance())});
            }
        }
        try {
            ExportUtil.exportPDF(f, "Bank Export", rows, header);
            JOptionPane.showMessageDialog(frame, "PDF exported to " + f.getAbsolutePath());
        } catch (Exception ex) { showError("PDF export failed: " + ex.getMessage()); ex.printStackTrace(); }
    }

    // Login (file mode: PINs optional)
    private void showLoginDialogIfNeeded() {
        int res = JOptionPane.showConfirmDialog(frame, "Would you like to login as a customer? (No = guest)", "Login", JOptionPane.YES_NO_OPTION);
        if (res != JOptionPane.YES_OPTION) return;
        JPanel p = new JPanel(new GridLayout(2,2,6,6));
        p.add(new JLabel("Customer ID:"));
        JTextField idField = new JTextField();
        p.add(idField);
        p.add(new JLabel("PIN (not stored file-mode):"));
        JPasswordField pinField = new JPasswordField();
        p.add(pinField);
        int r = JOptionPane.showConfirmDialog(frame, p, "Login", JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;
        String id = idField.getText().trim();
        if (id.isEmpty()) { log("Continuing as guest"); return; }
        if (!customers.containsKey(id)) { showError("Customer not found"); return; }
        // file-mode: no PIN verification unless you persist it
        loggedInCustomerId = id;
        log("Logged in as " + id + " (PIN not verified in file mode)");
    }

    // ---------------- Persistence ----------------
    @SuppressWarnings("unchecked")
    private void loadData() {
        File f = new File(DATA_FILE);
        if (!f.exists()) {
            customers = new LinkedHashMap<>();
            accounts = new LinkedHashMap<>();
            customerCount = 0;
            accountCount = 0;
            return;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Object o1 = ois.readObject();
            Object o2 = ois.readObject();
            if (o1 instanceof Map) customers = (Map<String, Customer>) o1;
            if (o2 instanceof Map) accounts = (Map<String, Account>) o2;

            customerCount = customers.keySet().stream().mapToInt(k -> {
                try { return Integer.parseInt(k.substring(1)); } catch (Exception ex) { return 0; }
            }).max().orElse(0);
            accountCount = accounts.keySet().stream().mapToInt(k -> {
                try { return Integer.parseInt(k.substring(2)); } catch (Exception ex) { return 0; }
            }).max().orElse(0);

            availableCustomerIds.clear();
            for (int i = 1; i <= customerCount; i++) {
                String id = String.format("C%04d", i);
                if (!customers.containsKey(id)) availableCustomerIds.offer(i);
            }
            availableAccountIds.clear();
            for (int i = 1; i <= accountCount; i++) {
                String id = String.format("AC%04d", i);
                if (!accounts.containsKey(id)) availableAccountIds.offer(i);
            }
            log("Loaded data from " + DATA_FILE);
        } catch (Exception ex) {
            log("Failed to load data: " + ex.getMessage());
            customers = new LinkedHashMap<>();
            accounts = new LinkedHashMap<>();
            customerCount = 0; accountCount = 0;
            availableCustomerIds.clear(); availableAccountIds.clear();
        }
    }

    private void saveData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(customers);
            oos.writeObject(accounts);
            log("Saved to " + DATA_FILE);
        } catch (Exception ex) {
            log("Save failed: " + ex.getMessage());
        }
    }

    // ---------------- Utilities ----------------
    private void showError(String msg) {
        JOptionPane.showMessageDialog(frame, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            if (logArea != null) {
                logArea.append(msg + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            } else {
                System.out.println(msg);
            }
        });
    }

    private void updateDashboard() {
        SwingUtilities.invokeLater(() -> {
            if (dashboardArea == null) return;
            dashboardArea.setText("");
            String q = (searchField == null || searchField.getText() == null) ? "" : searchField.getText().trim().toLowerCase();
            if (customers.isEmpty()) {
                dashboardArea.append("No customers\n");
                return;
            }
            for (Customer c : customers.values()) {
                boolean match = q.isEmpty() || c.getId().toLowerCase().contains(q) || c.getName().toLowerCase().contains(q)
                        || c.getAccounts().stream().anyMatch(a -> a.getAccountNumber().toLowerCase().contains(q));
                if (!match) continue;
                dashboardArea.append(String.format("%s — %s\n", c.getId(), c.getName()));
                for (Account a : c.getAccounts()) {
                    dashboardArea.append(String.format("  %s | %s | Bal: \u20B9%,.2f\n", a.getAccountNumber(), a.getAccountType(), a.getBalance()));
                }
                dashboardArea.append("-------------------------------\n");
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BankingApp::new);
    }

    // ---------------- Custom UI components (Dark Glass + Neon Glow) ----------------

    static class GlassPanel extends JPanel {
        private final int arc;
        private final Color base;

        GlassPanel(int arc, Color base) {
            this.arc = arc;
            this.base = base;
            setOpaque(false);
            setBorder(new EmptyBorder(10, 10, 10, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // subtle drop "shadow"
            g2.setColor(new Color(0,0,0,120));
            g2.fillRoundRect(6, 6, w - 12, h - 12, arc, arc);

            // dark frosted rounded rectangle (semi-transparent)
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(0,0,w - 12, h - 12, arc, arc);
            GradientPaint gp = new GradientPaint(0,0, new Color(40,42,46,220), 0, h, base);
            g2.setPaint(gp);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.88f));
            g2.fill(rr);

            // soft inner highlight (top-left)
            g2.setColor(new Color(255,255,255,10));
            g2.fillRoundRect(0, 0, w - 12, (h - 12)/4, arc, arc);

            // subtle neon accent border
            g2.setColor(new Color(30, 180, 220, 60));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(rr);

            g2.dispose();

            super.paintComponent(g);
        }

        @Override
        public Insets getInsets() {
            return new Insets(12, 14, 12, 14);
        }
    }

    static class GlowButton extends JButton {
        private Color bg = new Color(28,30,34,240);
        private Color fg = new Color(220,230,240);
        private Color glow = new Color(30, 200, 255, 160); // cyan neon
        private boolean hover = false;
        private boolean armed = false;

        GlowButton(String text) {
            super(text);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(fg);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(8,14,8,14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override
                public void mouseExited(MouseEvent e) { hover = false; armed = false; repaint(); }
                @Override
                public void mousePressed(MouseEvent e) { armed = true; repaint(); }
                @Override
                public void mouseReleased(MouseEvent e) { armed = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int arc = Math.min(h, 14);
            RoundRectangle2D rr = new RoundRectangle2D.Float(0, 0, w-1, h-1, arc, arc);

            // background
            if (hover) {
                g2.setPaint(new GradientPaint(0,0, bg.brighter(), 0,h, bg));
            } else {
                g2.setPaint(new GradientPaint(0,0, bg, 0,h, bg.darker()));
            }
            g2.fill(rr);

            // glow ring on hover
            if (hover) {
                g2.setColor(glow);
                for (int i = 4; i >= 1; i--) {
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (0.10f * (i/4f))));
                    g2.setStroke(new BasicStroke(i+1f));
                    g2.draw(new RoundRectangle2D.Float(-i, -i, w-1 + i*2, h-1 + i*2, arc + i*2, arc + i*2));
                }
            }

            // pressed effect
            if (armed) {
                g2.setColor(new Color(0,0,0,80));
                g2.fill(rr);
            }

            // thin border
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f));
            g2.setColor(new Color(120,130,140,80));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(rr);

            // text
            FontMetrics fm = g2.getFontMetrics(getFont());
            Rectangle r = rr.getBounds();
            int tx = (r.width - fm.stringWidth(getText()))/2;
            int ty = (r.height - fm.getHeight())/2 + fm.getAscent();
            g2.setColor(getForeground());
            g2.setFont(getFont());
            g2.drawString(getText(), tx, ty);

            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.width += 20;
            d.height = Math.max(d.height, 36);
            return d;
        }
    }
}
