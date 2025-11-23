import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

abstract class Account implements Serializable {
    private static final long serialVersionUID = 1L;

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

    public String getAccountNumber() { return accountNumber; }
    public double getBalance() { return balance; }
    public String getCustomerId() { return customerId; }
    public List<Transaction> getTransactions() { return transactions; }

    public abstract String getAccountType();

    public void deposit(double amount) {
        balance += amount;
        transactions.add(new Transaction("Deposit", amount));
    }

    public boolean withdraw(double amount) {
        if (amount <= balance) {
            balance -= amount;
            transactions.add(new Transaction("Withdraw", amount));
            return true;
        }
        return false;
    }
}
