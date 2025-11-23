class SavingsAccount extends Account {
    private static final long serialVersionUID = 1L;

    public SavingsAccount(String accountNumber, String customerId, double initialBalance) {
        super(accountNumber, customerId, initialBalance);
    }

    @Override
    public String getAccountType() { return "Savings"; }
}
