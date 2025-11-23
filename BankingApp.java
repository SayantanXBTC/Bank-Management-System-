import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date; 
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import javax.swing.BorderFactory; 
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;

// ==============================================================================
// CUSTOMER CLASS
// This class represents a customer. It stores their personal details
// and manages a list of their accounts and transactions.
// Implements Serializable to allow saving/loading customer data.
// ==============================================================================
class Customer implements Serializable {
    private static final long serialVersionUID = 1L; // Unique ID for serialization
    private String id;
    private String name;
    private List<Account> accounts;
    private List<Transaction> transactions;

    public Customer(String id, String name) {
        this.id = id;
        this.name = name;
        this.accounts = new ArrayList<>();
        this.transactions = new ArrayList<>();
    }

    // Getters for customer properties
    public String getId() { return id; }
    public String getName() { return name; }
    public List<Account> getAccounts() { return accounts; }
    public List<Transaction> getTransactions() { return transactions; }

    // Methods to manage accounts and transactions
    public void addAccount(Account acc) { accounts.add(acc); }
    public void addTransaction(Transaction t) { transactions.add(t); }
}

// ==============================================================================
// ACCOUNT CLASSES
// This section defines the base Account class and its specific subclasses.
// The Account class is abstract and handles common banking operations like
// deposit and withdrawal. The subclasses, SavingsAccount and CurrentAccount,
// inherit from Account to represent different types of accounts.
// Implements Serializable to allow saving/loading account data.
// ==============================================================================
abstract class Account implements Serializable {
    private static final long serialVersionUID = 1L; // Unique ID for serialization
    private String accountNumber;
    protected double balance;
    private String customerId;
    private List<Transaction> transactions;

    public Account(String accountNumber, String customerId, double initialBalance) {
        this.accountNumber = accountNumber;
        this.balance = initialBalance;
        this.customerId = customerId;
        this.transactions = new ArrayList<>();
        this.transactions.add(new Transaction("Initial Deposit", initialBalance));
    }

    // Getters for account properties
    public String getAccountNumber() { return accountNumber; }
    public double getBalance() { return balance; }
    public String getCustomerId() { return customerId; }
    public List<Transaction> getTransactions() { return transactions; }
    public abstract String getAccountType(); // Abstract method for account type

    // Method to deposit funds
    public void deposit(double amount) {
        balance += amount;
        transactions.add(new Transaction("Deposit", amount));
    }

    // Method to withdraw funds
    public boolean withdraw(double amount) {
        if (amount <= balance) {
            balance -= amount;
            transactions.add(new Transaction("Withdraw", amount));
            return true;
        }
        return false;
    }
}

class SavingsAccount extends Account {
    private static final long serialVersionUID = 1L; // Unique ID for serialization
    public SavingsAccount(String accountNumber, String customerId, double initialBalance) {
        super(accountNumber, customerId, initialBalance);
    }
    @Override
    public String getAccountType() { return "Savings"; }
}

class CurrentAccount extends Account {
    private static final long serialVersionUID = 1L; // Unique ID for serialization
    public CurrentAccount(String accountNumber, String customerId, double initialBalance) {
        super(accountNumber, customerId, initialBalance);
    }
    @Override
    public String getAccountType() { return "Current"; }
}

// ==============================================================================
// TRANSACTION CLASS
// This class stores details for each financial transaction, including
// the transaction type, amount, and timestamp.
// Implements Serializable to allow saving/loading transaction data.
// ==============================================================================
class Transaction implements Serializable {
    private static final long serialVersionUID = 1L; // Unique ID for serialization
    private String type;
    private double amount;
    private Date date;

    public Transaction(String type, double amount) {
        this.type = type;
        this.amount = amount;
        this.date = new Date();
    }

    public Transaction(String customerId, String accountNo, String type, double amount) {
        this.type = type + " (Cust:" + customerId + ", Acc:" + accountNo + ")";
        this.amount = amount;
        this.date = new Date();
    }

    // Getters for transaction properties
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public Date getDate() { return date; }

    public void setType(String type) {
        this.type = type;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public void setDate(Date date) {
        this.date = date;
    }
}

// ==============================================================================
// MAIN BANKING APP CLASS
// This is the main class that sets up the GUI and contains all the core logic
// for the banking application, including creating, managing, and saving accounts.
// ==============================================================================
public class BankingApp {

    // GUI Components
    private JFrame frame;
    private JTextArea transactionLogArea;
    private JTextArea dashboardArea;
    private JTextField searchField;
    
    // Data Storage Maps
    private Map<String, Customer> customers;
    private Map<String, Account> accounts;

    // Counters for generating unique IDs (tracks highest ID ever issued)
    private static int customerCount = 0;
    private static int accountCount = 0;

    // Priority Queues to store available (deleted) customer and account IDs
    // This allows reusing the smallest available ID first.
    private static PriorityQueue<Integer> availableCustomerIds = new PriorityQueue<>();
    private static PriorityQueue<Integer> availableAccountNumbers = new PriorityQueue<>();
    
    // Hardcoded Forex Rates for conversion
    private static final Map<String, Double> forexRates = new HashMap<>();
    static {
        forexRates.put("USD", 87.53);
        forexRates.put("EUR", 102.41);
        forexRates.put("GBP", 118.21);
    }

    // Constructor to initialize the application
    public BankingApp() {
        customers = new HashMap<>();
        accounts = new HashMap<>();
        initializeUI();
    }

    // Method to apply consistent styling to all JButtons
    private void styleButton(JButton button, String text, String iconPath, Color bgColor, Color hoverColor) {
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setText("<html><center>" + text + "</center></html>");
        if (iconPath != null) {
            button.setIcon(new ImageIcon(iconPath));
            button.setHorizontalTextPosition(SwingConstants.CENTER);
            button.setVerticalTextPosition(SwingConstants.BOTTOM);
            button.setMargin(new Insets(10, 10, 10, 10));
        }
        button.setBackground(bgColor);
        button.setForeground(Color.BLACK);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bgColor.darker(), 2),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(hoverColor);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
    }

    // ==========================================================================
    // GUI INITIALIZATION
    // This method sets up the main application window, menu bar, panels,
    // and all interactive components like buttons and text areas.
    // ==========================================================================
    private void initializeUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        frame = new JFrame("Bank Management System");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE); // Handle closing manually
        frame.setSize(1400, 800);
        frame.setLayout(new BorderLayout(20, 20));
        frame.getContentPane().setBackground(new Color(18, 18, 18));

        // Add a window listener to save data when the application is closed
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveData();
                frame.dispose();
                System.exit(0);
            }
        });

        // Set up the menu bar
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(new Color(30, 30, 30));
        JMenu viewMenu = new JMenu("File");
        viewMenu.setForeground(Color.WHITE);
        
        JMenuItem fullScreenItem = new JMenuItem("Toggle Fullscreen");
        fullScreenItem.setBackground(new Color(30, 30, 30));
        fullScreenItem.setForeground(Color.WHITE);
        fullScreenItem.addActionListener(e -> {
            frame.dispose();
            frame.setExtendedState(frame.getExtendedState() ^ JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        });
        
        viewMenu.add(fullScreenItem);
        menuBar.add(viewMenu);
        frame.setJMenuBar(menuBar);

        // Top welcome label
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(18, 18, 18));
        JLabel welcomeLabel = new JLabel("Welcome to the Bank Management System", SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        welcomeLabel.setForeground(new Color(100, 255, 218));
        topPanel.add(welcomeLabel, BorderLayout.CENTER);
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        frame.add(topPanel, BorderLayout.NORTH);

        // Main content panel
        JPanel mainContentPanel = new JPanel(new BorderLayout(20, 20));
        mainContentPanel.setBackground(new Color(18, 18, 18));
        mainContentPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 20, 20));

        // Button Panel for all banking actions
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(new Color(18, 18, 18));
        buttonPanel.setLayout(new GridLayout(2, 5, 15, 15));

        Color buttonColor = new Color(100, 255, 218);
        Color buttonHover = new Color(50, 200, 150);

        JButton createButton = new JButton("<html><center>Create<br>Account</center></html>");
        JButton depositButton = new JButton("<html><center>Deposit<br>Money</center></html>");
        JButton withdrawButton = new JButton("<html><center>Withdraw<br>Money</center></html>");
        JButton transferButton = new JButton("<html><center>Transfer<br>Money</center></html>");
        JButton exchangeButton = new JButton("<html><center>Exchange<br>Currency</center></html>"); // Re-added button
        JButton interestButton = new JButton("<html><center>Calculate<br>Interest</center></html>");
        JButton statementButton = new JButton("<html><center>View<br>Statement</center></html>");
        JButton historyButton = new JButton("<html><center>Account<br>History</center></html>");
        JButton closeButton = new JButton("<html><center>Close<br>Account</center></html>");
        JButton clearButton = new JButton("<html><center>Clear Log</center></html>");
        
        // Apply styling and add buttons to the panel
        styleButton(createButton, "Create<br>Account", null, buttonColor, buttonHover);
        styleButton(depositButton, "Deposit", null, buttonColor, buttonHover);
        styleButton(withdrawButton, "Withdraw", null, buttonColor, buttonHover);
        styleButton(transferButton, "Transfer", null, buttonColor, buttonHover);
        styleButton(exchangeButton, "Exchange<br>Currency", null, buttonColor, buttonHover);
        styleButton(interestButton, "Calculate<br>Interest", null, buttonColor, buttonHover);
        styleButton(statementButton, "View<br>Statement", null, buttonColor, buttonHover);
        styleButton(historyButton, "Account<br>History", null, buttonColor, buttonHover);
        styleButton(closeButton, "Close<br>Account", null, buttonColor, buttonHover);
        styleButton(clearButton, "Clear Log", null, buttonColor, buttonHover);
        
        buttonPanel.add(createButton);
        buttonPanel.add(depositButton);
        buttonPanel.add(withdrawButton);
        buttonPanel.add(transferButton);
        buttonPanel.add(exchangeButton); // Add the exchange currency button 
        buttonPanel.add(interestButton);
        buttonPanel.add(statementButton);
        buttonPanel.add(historyButton);
        buttonPanel.add(closeButton);
        buttonPanel.add(clearButton);

        mainContentPanel.add(buttonPanel, BorderLayout.NORTH);

        // Central panel for transaction log and dashboard
        JPanel centralPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        centralPanel.setBackground(new Color(18, 18, 18));

        // Transaction Log Panel
        JPanel transactionLogPanel = new JPanel(new BorderLayout());
        transactionLogPanel.setBackground(new Color(18, 18, 18));
        TitledBorder logBorder = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 60)), "Transaction Log",
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Segoe UI", Font.BOLD, 18), new Color(100, 255, 218)
        );
        logBorder.setTitleJustification(TitledBorder.CENTER);
        transactionLogPanel.setBorder(logBorder);

        transactionLogArea = new JTextArea();
        transactionLogArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        transactionLogArea.setEditable(false);
        transactionLogArea.setBackground(new Color(30, 30, 30));
        transactionLogArea.setForeground(new Color(255, 255, 255));
        transactionLogArea.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JScrollPane logScrollPane = new JScrollPane(transactionLogArea);
        logScrollPane.setBorder(null);
        transactionLogPanel.add(logScrollPane, BorderLayout.CENTER);

        // Dashboard Panel
        JPanel dashboardPanel = new JPanel(new BorderLayout());
        dashboardPanel.setBackground(new Color(18, 18, 18));
        TitledBorder dashBorder = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 60)), "Dashboard",
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Segoe UI", Font.BOLD, 18), new Color(100, 255, 218)
        );
        dashBorder.setTitleJustification(TitledBorder.CENTER);
        dashboardPanel.setBorder(dashBorder);

        // Search bar on the dashboard
        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchPanel.setBackground(new Color(18, 18, 18));
        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setForeground(Color.WHITE);
        searchField = new JTextField();
        searchField.setBackground(new Color(30, 30, 30));
        searchField.setForeground(Color.WHITE);
        searchField.setCaretColor(Color.WHITE);
        searchField.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 60)));
        searchPanel.add(searchLabel, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        dashboardPanel.add(searchPanel, BorderLayout.NORTH);

        dashboardArea = new JTextArea();
        dashboardArea.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        dashboardArea.setEditable(false);
        dashboardArea.setBackground(new Color(30, 30, 30));
        dashboardArea.setForeground(new Color(255, 255, 255));
        dashboardArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane dashboardScrollPane = new JScrollPane(dashboardArea);
        dashboardScrollPane.setBorder(null);
        dashboardPanel.add(dashboardScrollPane, BorderLayout.CENTER);
        
        // Listener for the search field to update the dashboard dynamically
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateFilteredDashboard(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateFilteredDashboard(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateFilteredDashboard(); }
        });

        centralPanel.add(transactionLogPanel);
        centralPanel.add(dashboardPanel);
        mainContentPanel.add(centralPanel, BorderLayout.CENTER);

        frame.add(mainContentPanel, BorderLayout.CENTER);
        
        frame.setVisible(true);

        // Add action listeners to all buttons
        createButton.addActionListener(e -> { createAccount(); updateDashboard(); });
        depositButton.addActionListener(e -> { deposit(); updateDashboard(); });
        withdrawButton.addActionListener(e -> { withdraw(); updateDashboard(); });
        transferButton.addActionListener(e -> { transfer(); updateDashboard(); });
        exchangeButton.addActionListener(e -> { exchangeCurrency(); updateDashboard(); }); // Add action listener
        interestButton.addActionListener(e -> { calculateInterest(); updateDashboard(); });
        statementButton.addActionListener(e -> viewStatement());
        historyButton.addActionListener(e -> viewAccountHistory());
        closeButton.addActionListener(e -> { closeAccount(); updateDashboard(); });
        clearButton.addActionListener(e -> transactionLogArea.setText(""));
    }
    
    // ==========================================================================
    // DATA PERSISTENCE
    // Methods to save and load banking data to/from a serialized file.
    // This allows the application to retain data between sessions.
    // Also handles the loading and reconstruction of available IDs.
    // ==========================================================================
    @SuppressWarnings("unchecked")
    private void loadData() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream("banking_data.ser"))) {
            customers = (Map<String, Customer>) ois.readObject();
            accounts = (Map<String, Account>) ois.readObject();
            
            // Determine the highest existing customer ID and account number
            int maxCustomerId = customers.values().stream()
                                    .map(c -> Integer.parseInt(c.getId().substring(1)))
                                    .max(Integer::compare)
                                    .orElse(0);
            int maxAccountNumber = accounts.values().stream()
                                   .map(acc -> Integer.parseInt(acc.getAccountNumber().substring(2)))
                                   .max(Integer::compare)
                                   .orElse(0);

            // Set the static counters to the highest ID found, so new IDs increment correctly
            customerCount = maxCustomerId;
            accountCount = maxAccountNumber;

            // Clear available IDs and repopulate based on gaps in existing IDs
            availableCustomerIds.clear();
            for (int i = 1; i <= customerCount; i++) {
                if (!customers.containsKey("C" + String.format("%04d", i))) {
                    availableCustomerIds.offer(i);
                }
            }

            availableAccountNumbers.clear();
            for (int i = 1; i <= accountCount; i++) {
                if (!accounts.containsKey("AC" + String.format("%04d", i))) {
                    availableAccountNumbers.offer(i);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logMessage("No previous banking data found or error loading data: " + e.getMessage());
            // If loading fails, initialize empty data structures and counters
            customers = new HashMap<>();
            accounts = new HashMap<>();
            customerCount = 0;
            accountCount = 0;
            availableCustomerIds.clear();
            availableAccountNumbers.clear();
        }
    }

    private void saveData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("banking_data.ser"))) {
            oos.writeObject(customers);
            oos.writeObject(accounts);
            logMessage("Data saved successfully!");
        } catch (IOException e) {
            logMessage("Error saving data: " + e.getMessage());
        }
    }

    // Method to log messages to the transaction log area on the GUI
    private void logMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            transactionLogArea.append(message + "\n");
            transactionLogArea.setCaretPosition(transactionLogArea.getDocument().getLength());
        });
    }

    // Method to update the dashboard display
    private void updateDashboard() {
        SwingUtilities.invokeLater(() -> updateFilteredDashboard());
    }

    // Method to update the dashboard based on the search filter
    private void updateFilteredDashboard() {
        dashboardArea.setText("--- Dashboard ---\n");
        String searchText = searchField.getText().toLowerCase();
        if (customers.isEmpty()) {
            dashboardArea.append("No customers found.\n");
            return;
        }
        for (Customer c : customers.values()) {
            boolean matches = c.getName().toLowerCase().contains(searchText) || c.getAccounts().stream()
                .anyMatch(acc -> acc.getAccountNumber().toLowerCase().contains(searchText));
            if (matches) {
                dashboardArea.append("\n👤 " + c.getName() + " (ID: " + c.getId() + ")\n");
                for (Account acc : c.getAccounts()) {
                    String balanceText = "  - " + acc.getAccountType() + " Acc: " + acc.getAccountNumber() + " | Bal: ₹" + String.format("%,.2f", acc.getBalance());
                    dashboardArea.append(balanceText + "\n");
                }
                dashboardArea.append("---------------------\n");
            }
        }
    }

    // ==========================================================================
    // CORE BANKING OPERATIONS
    // This section contains all the logic for performing banking actions,
    // triggered by button clicks.
    // ==========================================================================

    // Method to create a new customer account
    private void createAccount() {
        String name = JOptionPane.showInputDialog(frame, "Enter Customer Name:");
        if (name == null || name.trim().isEmpty()) return;

        Object[] currencyOptions = {"USD", "EUR", "GBP", "INR"};
        String initialCurrency = (String) JOptionPane.showInputDialog(frame,
                "Select initial currency:",
                "Currency Selection",
                JOptionPane.QUESTION_MESSAGE,
                null,
                currencyOptions,
                currencyOptions[0]);

        if (initialCurrency == null) return;
        
        String balanceStr = JOptionPane.showInputDialog(frame, "Enter Starting Balance in " + initialCurrency + ":");
        if (balanceStr == null) return;
        
        try {
            double initialBalance = Double.parseDouble(balanceStr);
            if (initialBalance <= 0) {
                JOptionPane.showMessageDialog(frame, "Starting balance must be positive.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Convert initial balance to INR if a foreign currency is selected
            double balanceInINR = (initialCurrency.equals("INR")) ? initialBalance : initialBalance * forexRates.get(initialCurrency);

            if (balanceInINR < 500) {
                 JOptionPane.showMessageDialog(frame, "Starting balance must be at least ₹500 after conversion.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Object[] options = {"Savings", "Current"};
            int accountTypeChoice = JOptionPane.showOptionDialog(frame, 
                "Select Account Type:", 
                "Account Creation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

            if (accountTypeChoice == JOptionPane.CLOSED_OPTION) return;

            // Generate new customer ID, reusing if available
            int customerIdNum;
            if (!availableCustomerIds.isEmpty()) {
                customerIdNum = availableCustomerIds.poll(); // Reuse smallest available ID
            } else {
                customerIdNum = ++customerCount; // Generate new ID
            }
            String newCustomerId = "C" + String.format("%04d", customerIdNum);
            Customer newCustomer = new Customer(newCustomerId, name);

            // Generate new account number, reusing if available
            int accountNumberNum;
            if (!availableAccountNumbers.isEmpty()) {
                accountNumberNum = availableAccountNumbers.poll(); // Reuse smallest available ID
            } else {
                accountNumberNum = ++accountCount; // Generate new ID
            }
            String newAccNum = "AC" + String.format("%04d", accountNumberNum);
            Account newAcc;
            String accountType;

            if (accountTypeChoice == 0) {
                newAcc = new SavingsAccount(newAccNum, newCustomerId, balanceInINR);
                accountType = "Savings";
            } else {
                newAcc = new CurrentAccount(newAccNum, newCustomerId, balanceInINR);
                accountType = "Current";
            }

            newCustomer.addAccount(newAcc);
            customers.put(newCustomerId, newCustomer);
            accounts.put(newAccNum, newAcc);

            logMessage("✅ Created " + accountType + " account " + newAccNum + " for " + newCustomer.getName() + " with an initial balance of " + initialBalance + " " + initialCurrency + " (₹" + String.format("%,.2f", balanceInINR) + ").");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid amount entered.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Method to deposit money into an account
    private void deposit() {
        String accNum = JOptionPane.showInputDialog(frame, "Enter Account Number:");
        if (accNum == null || !accounts.containsKey(accNum)) {
            JOptionPane.showMessageDialog(frame, "Account not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String amtStr = JOptionPane.showInputDialog(frame, "Enter amount to deposit:");
        try {
            double amt = Double.parseDouble(amtStr);
            if (amt <= 0) {
                JOptionPane.showMessageDialog(frame, "Amount must be positive.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Account acc = accounts.get(accNum);
            acc.deposit(amt);
            Customer c = customers.get(acc.getCustomerId());
            c.addTransaction(new Transaction(c.getId(), accNum, "Deposit", amt));
            logMessage("💵 Deposited ₹" + String.format("%,.2f", amt) + " to account " + accNum + ".");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid amount entered.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Method to withdraw money from an account
    private void withdraw() {
        String accNum = JOptionPane.showInputDialog(frame, "Enter Account Number:");
        if (accNum == null || !accounts.containsKey(accNum)) {
            JOptionPane.showMessageDialog(frame, "Account not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String amtStr = JOptionPane.showInputDialog(frame, "Enter amount to withdraw:");
        try {
            double amt = Double.parseDouble(amtStr);
            if (amt <= 0) {
                JOptionPane.showMessageDialog(frame, "Amount must be positive.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Account acc = accounts.get(accNum);
            if (acc.withdraw(amt)) {
                Customer c = customers.get(acc.getCustomerId());
                c.addTransaction(new Transaction(c.getId(), accNum, "Withdraw", amt));
                logMessage("💸 Withdrawn ₹" + String.format("%,.2f", amt) + " from account " + accNum + ".");
            } else {
                logMessage("❌ Insufficient balance in account " + accNum + ".");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid amount entered.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Method to transfer money between two accounts
    private void transfer() {
        String fromAccNum = JOptionPane.showInputDialog(frame, "Enter From Account Number:");
        String toAccNum = JOptionPane.showInputDialog(frame, "Enter To Account Number:");
        if (fromAccNum == null || toAccNum == null || !accounts.containsKey(fromAccNum) || !accounts.containsKey(toAccNum)) {
            JOptionPane.showMessageDialog(frame, "One or both accounts not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String amtStr = JOptionPane.showInputDialog(frame, "Enter transfer amount:");
        try {
            double amt = Double.parseDouble(amtStr);
            if (amt <= 0) {
                JOptionPane.showMessageDialog(frame, "Amount must be positive.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Account fromAcc = accounts.get(fromAccNum);
            Account toAcc = accounts.get(toAccNum);
            if (fromAcc.withdraw(amt)) {
                toAcc.deposit(amt);
                customers.get(fromAcc.getCustomerId()).addTransaction(new Transaction(fromAcc.getCustomerId(), fromAccNum, "Transfer Out to " + toAccNum, amt));
                customers.get(toAcc.getCustomerId()).addTransaction(new Transaction(toAcc.getCustomerId(), toAccNum, "Transfer In from " + fromAccNum, amt));
                logMessage("➡️ Transferred ₹" + String.format("%,.2f", amt) + " from " + fromAccNum + " to " + toAccNum + " successfully.");
            } else {
                logMessage("❌ Transfer failed: insufficient balance in account " + fromAccNum + ".");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid amount entered.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // Method to handle currency exchange (standalone converter)
    private void exchangeCurrency() {
        Object[] fromCurrencyOptions = {"INR", "USD", "EUR", "GBP"};
        String fromCurrency = (String) JOptionPane.showInputDialog(frame,
                "Select currency to convert from:",
                "Currency Exchange",
                JOptionPane.QUESTION_MESSAGE,
                null,
                fromCurrencyOptions,
                fromCurrencyOptions[0]);
        if (fromCurrency == null) return;

        Object[] toCurrencyOptions = {"USD", "EUR", "GBP", "INR"};
        String toCurrency = (String) JOptionPane.showInputDialog(frame,
                "Select currency to convert to:",
                "Currency Exchange",
                JOptionPane.QUESTION_MESSAGE,
                null,
                toCurrencyOptions,
                toCurrencyOptions[0]);
        if (toCurrency == null) return;

        String amountStr = JOptionPane.showInputDialog(frame, "Enter amount in " + fromCurrency + " to exchange:");
        try {
            double amountToConvert = Double.parseDouble(amountStr);
            if (amountToConvert <= 0) {
                JOptionPane.showMessageDialog(frame, "Amount must be positive.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            double amountInINR;
            if (fromCurrency.equals("INR")) {
                amountInINR = amountToConvert;
            } else {
                amountInINR = amountToConvert * forexRates.get(fromCurrency);
            }

            double convertedAmount;
            if (toCurrency.equals("INR")) {
                convertedAmount = amountInINR;
            } else {
                convertedAmount = amountInINR / forexRates.get(toCurrency);
            }
            
            logMessage("🔄 Converted " + String.format("%,.2f", amountToConvert) + " " + fromCurrency + " to " + String.format("%,.2f", convertedAmount) + " " + toCurrency + ".");
            
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid amount entered.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (NullPointerException e) {
             JOptionPane.showMessageDialog(frame, "Forex rate for selected currency not found.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Method to calculate interest for a savings account
    private void calculateInterest() {
        String accNum = JOptionPane.showInputDialog(frame, "Enter Account Number:");
        if (accNum == null || !accounts.containsKey(accNum)) {
            JOptionPane.showMessageDialog(frame, "Account not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Account acc = accounts.get(accNum);
        if (acc instanceof SavingsAccount) {
            double interest = acc.getBalance() * 0.05;
            logMessage("📈 Calculated interest for account " + acc.getAccountNumber() + " is: ₹" + String.format("%,.2f", interest));
        } else {
            logMessage("❌ Interest cannot be calculated for a Current Account.");
        }
    }

    // Method to view a customer's full transaction statement
    private void viewStatement() {
        String id = JOptionPane.showInputDialog(frame, "Enter Customer ID:");
        if (id == null || !customers.containsKey(id)) {
            JOptionPane.showMessageDialog(frame, "Customer not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Customer c = customers.get(id);
        logMessage("\n--- 📄 Full Statement for Customer " + id + " - " + c.getName() + " ---\n");
        if (c.getTransactions().isEmpty()) {
            logMessage("No transactions found for this customer.\n");
        } else {
            for (Transaction t : c.getTransactions()) {
                logMessage(t.getDate() + " | " + t.getType() + " | Amount: ₹" + String.format("%,.2f", t.getAmount()));
            }
        }
        logMessage("-------------------------------------------\n");
    }

    // Method to view a specific account's transaction history
    private void viewAccountHistory() {
        String accNum = JOptionPane.showInputDialog(frame, "Enter Account Number to view history:");
        if (accNum == null || !accounts.containsKey(accNum)) {
            JOptionPane.showMessageDialog(frame, "Account not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Account acc = accounts.get(accNum);
        logMessage("\n--- 📜 Transaction History for Account " + accNum + " ---\n");
        if (acc.getTransactions().isEmpty()) {
            logMessage("No transactions found for this account.\n");
        } else {
            for (Transaction t : acc.getTransactions()) {
                logMessage(t.getDate() + " | " + t.getType() + " | Amount: ₹" + String.format("%,.2f", t.getAmount()));
            }
        }
        logMessage("Current Balance: ₹" + String.format("%,.2f", acc.getBalance()) + "\n");
        logMessage("----------------------------------------------\n");
    }

    // Method to close an account
    private void closeAccount() {
        String accNum = JOptionPane.showInputDialog(frame, "Enter Account Number to close:");
        if (accNum == null || !accounts.containsKey(accNum)) {
            JOptionPane.showMessageDialog(frame, "Account not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(frame, "Are you sure you want to close account " + accNum + "? This action cannot be undone.", "Confirm Account Closure", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            logMessage("Account closure canceled.");
            return;
        }

        Account acc = accounts.get(accNum);
        if (acc.getBalance() > 0) {
            JOptionPane.showMessageDialog(frame, "Cannot close account. Balance must be zero.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        Customer c = customers.get(acc.getCustomerId());
        c.getAccounts().remove(acc);
        accounts.remove(accNum);

        // Add the deleted account number back to the available pool
        int deletedAccNum = Integer.parseInt(accNum.substring(2));
        availableAccountNumbers.offer(deletedAccNum);

        if (c.getAccounts().isEmpty()) {
            customers.remove(c.getId());
            // Add the deleted customer ID back to the available pool
            int deletedCustomerId = Integer.parseInt(c.getId().substring(1));
            availableCustomerIds.offer(deletedCustomerId);
            logMessage("Account " + accNum + " closed. Customer " + c.getId() + " removed.");
        } else {
            logMessage("Account " + accNum + " closed.");
        }
    }

    // ==========================================================================
    // MAIN METHOD
    // The entry point for the application. It creates an instance of BankingApp
    // and starts the GUI on the Event Dispatch Thread.
    // ==========================================================================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BankingApp app = new BankingApp();
            new Thread(() -> {
                app.loadData();
                SwingUtilities.invokeLater(() -> app.updateDashboard());
            }).start();
        });
    }
}