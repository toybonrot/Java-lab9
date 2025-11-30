import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;

class Account {
    private int balance;
    private final int id;
    private final Lock lock = new ReentrantLock();

    public Account(int id, int balance) {
        this.id = id;
        this.balance = balance;
    }

    public int getId() {
        return id;
    }

    public int getBalance() {
        return balance;
    }

    public void deposit(int amount) {
        balance += amount;
    }

    public void withdraw(int amount) {
        balance -= amount;
    }

    public Lock getLock() {
        return lock;
    }
}

class Bank {
    private final List<Account> accounts;

    public Bank(List<Account> accounts) {
        this.accounts = accounts;
    }

    public void transfer(Account from, Account to, int amount) {
        Account first = from.getId() < to.getId() ? from : to;
        Account second = from.getId() < to.getId() ? to : from;

        first.getLock().lock();
        second.getLock().lock();
        try {
            if (from.getBalance() >= amount) {
                from.withdraw(amount);
                to.deposit(amount);
            }
        } finally {
            second.getLock().unlock();
            first.getLock().unlock();
        }
    }

    public int totalBalance() {
        int sum = 0;
        for (Account a : accounts) {
            sum += a.getBalance();
        }
        return sum;
    }

    public List<Account> getAccounts() {
        return accounts;
    }
}

public class BankTest {
    public static void main(String[] args) throws InterruptedException {
        int numAccounts = 100;
        List<Account> accounts = new ArrayList<>();
        Random rnd = new Random();

        for (int i = 0; i < numAccounts; i++) {
            accounts.add(new Account(i, rnd.nextInt(1000)));
        }

        Bank bank = new Bank(accounts);
        int initialTotal = bank.totalBalance();
        System.out.println("Initial total: " + initialTotal);

        ExecutorService executor = Executors.newFixedThreadPool(50);
        for (int i = 0; i < 5000; i++) {
            executor.submit(() -> {
                Account from = accounts.get(rnd.nextInt(numAccounts));
                Account to = accounts.get(rnd.nextInt(numAccounts));
                int amount = rnd.nextInt(100);
                bank.transfer(from, to, amount);
            });
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        int finalTotal = bank.totalBalance();
        System.out.println("Final total: " + finalTotal);
        System.out.println("Transfer successful? " + (initialTotal == finalTotal));
    }
}