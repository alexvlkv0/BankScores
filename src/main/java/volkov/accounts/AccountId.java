package volkov.accounts;

record AccountId(long id) {
    public AccountId {
        if (id <= 0) throw new IllegalArgumentException("Id должно быть положительным целым числом");
    }
}
