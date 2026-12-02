package volkov.accounts;

/**
 * Неизменяемый положительный идентификатор банковского счёта.
 */
record AccountId(long id) {
    public AccountId {
        if (id <= 0) throw new IllegalArgumentException("Id должно быть положительным целым числом");
    }
}
