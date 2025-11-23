class CurrentAccount extends Account {
    private static final long serialVersionUID = 1L;

    public CurrentAccount(String accountNumber, String customerId, double initialBalance) {
        super(accountNumber, customerId, initialBalance);
    }

    @Override
    public String getAccountType() { return "Current"; }
}
