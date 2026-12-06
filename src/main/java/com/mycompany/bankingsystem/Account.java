/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A bank account on the server. Never sent to clients
 * (clients get AccountInfo instead, which has no password).
 *
 * Thread safety: every method that touches the balance or the history is
 * synchronized, so it holds this account's monitor (its built-in lock).
 * Different accounts have different monitors, so they never block each other.
 */
public class Account implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String accountNo;
    private final String ownerName;
    private final String password;
    private double balance;
    private boolean frozen;
    private final List<Transaction> history = new ArrayList<>();

    // login protection (self-protecting)
    private int failedAttempts;
    private long lockedUntil;

    public Account(String accountNo, String ownerName, String password, double initialBalance) {
        this.accountNo = accountNo;
        this.ownerName = ownerName;
        this.password = password;
        this.balance = initialBalance;
    }

    // ---------- money operations (thread-safe) ----------

    public synchronized void deposit(double amount) {
        checkUsable(amount);
        balance += amount;
        history.add(new Transaction("DEPOSIT", accountNo, null, amount, balance));
        notifyAll();                     // wake up any scheduled withdrawal waiting for money
    }

    public synchronized void withdraw(double amount) {
        checkUsable(amount);
        if (balance < amount) {
            throw new IllegalStateException("Insufficient balance");
        }
        balance -= amount;
        history.add(new Transaction("WITHDRAW", accountNo, null, amount, balance));
    }

    /**
     * Producer/consumer: waits until the balance is enough, then withdraws.
     * Deposits and incoming transfers are the "producers" that call notifyAll().
     * Call it in its own thread.
     */
    public synchronized void waitAndWithdraw(double amount) throws InterruptedException {
        checkUsable(amount);
        while (balance < amount) {       // while, not if: re-check after every wake-up
            wait();                      // releases this account's monitor while waiting
        }
        balance -= amount;
        history.add(new Transaction("SCHEDULED_WITHDRAW", accountNo, null, amount, balance));
    }

    // Used by transfer(): BankServiceImpl already holds BOTH accounts' monitors when calling these.
    void transferOut(double amount, String toAccNo) {
        checkUsable(amount);
        if (balance < amount) throw new IllegalStateException("Insufficient balance");
        balance -= amount;
        history.add(new Transaction("TRANSFER_OUT", accountNo, toAccNo, amount, balance));
    }

    void transferIn(double amount, String fromAccNo) {
        balance += amount;
        history.add(new Transaction("TRANSFER_IN", accountNo, fromAccNo, amount, balance));
        notifyAll();                     // money arrived: wake up a waiting scheduled withdrawal
    }

    // ---------- helpers ----------

    private void checkUsable(double amount) {
        if (frozen) throw new IllegalStateException("Account is frozen");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
    }

    public boolean checkPassword(String pass) {
        return password.equals(pass);
    }

    // readers use the same lock as the writers (like Venue.getLeft() in Lab 7)
    public synchronized double getBalance() { return balance; }

    public synchronized List<Transaction> getHistory() {
        return new ArrayList<>(history);           // copy, so nobody edits the real list
    }

    public String getAccountNo() { return accountNo; }
    public String getOwnerName() { return ownerName; }
    public synchronized boolean isFrozen() { return frozen; }
    public synchronized void setFrozen(boolean f) { frozen = f; }

    public synchronized int getFailedAttempts() { return failedAttempts; }
    public synchronized void setFailedAttempts(int n) { failedAttempts = n; }
    public synchronized long getLockedUntil() { return lockedUntil; }
    public synchronized void setLockedUntil(long t) { lockedUntil = t; }

    // ---------- saving (used by Storage) ----------

    // Hold this account's monitor while it is written, so a deposit can't change it halfway through a save
    private synchronized void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
    }
}
