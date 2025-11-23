import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

class Customer implements Serializable {
    private static final long serialVersionUID = 1L;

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

    public String getId() { return id; }
    public String getName() { return name; }
    public List<Account> getAccounts() { return accounts; }
    public List<Transaction> getTransactions() { return transactions; }

    public void addAccount(Account acc) { accounts.add(acc); }
    public void addTransaction(Transaction t) { transactions.add(t); }
}
