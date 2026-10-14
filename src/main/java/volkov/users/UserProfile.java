package volkov.users;

import volkov.accounts.BankAccount;

import java.util.Objects;

/**
 * Профиль пользователя, хранящий личные данные и привязанный банковский счёт.
 */
public class UserProfile {
    private String firstName;
    private String lastName;
    private BankAccount bankAccount;

    public UserProfile(String firstName, String lastName, BankAccount bankAccount) {
        setFirstName(firstName);
        setLastName(lastName);
        setBankAccount(bankAccount);
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("Имя не может быть пустым");
        }
        this.firstName = firstName.trim();
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Фамилия не может быть пустой");
        }
        this.lastName = lastName.trim();
    }

    public BankAccount getBankAccount() {
        return bankAccount;
    }

    public void setBankAccount(BankAccount bankAccount) {
        this.bankAccount = Objects.requireNonNull(bankAccount, "Банковский счёт не может быть null");
    }
}
