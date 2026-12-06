/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.rmi.RemoteException;
import java.rmi.server.RemoteServer;
import java.rmi.server.ServerNotActiveException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BankServiceImpl extends UnicastRemoteObject implements BankService {

    // shared data, protected with synchronized blocks
    private final Map<String, Account> accounts = new HashMap<>();
    private final Map<String, String> sessions = new HashMap<>();               // token -> accountNo
    private final Map<String, ClientCallback> clientCallbacks = new HashMap<>(); // accountNo -> callback
    private final List<AdminCallback> adminCallbacks = new ArrayList<>();
    private int nextAccountNumber = 1001;

    // thread pool for scheduled withdrawals
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public BankServiceImpl() throws RemoteException {
        super();
        Storage.Data data = Storage.load();
        if (data != null) {
            accounts.putAll(data.accounts);
            nextAccountNumber = data.nextAccountNumber;
            log("Loaded " + accounts.size() + " accounts from bank.dat");
        } else {
            addAccount("Yousef", "1234", 500);
            addAccount("Ahmad", "1234", 300);
            saveAll();
            log("No saved data, created demo accounts");
        }
    }

    // ===================== CUSTOMER METHODS =====================

    @Override
    public String login(String accNo, String password, ClientCallback cb) throws RemoteException {
        Account acc = findAccount(accNo);

        synchronized (acc) {
            long now = System.currentTimeMillis();
            if (now < acc.getLockedUntil()) {
                long secs = (acc.getLockedUntil() - now) / 1000;
                throw new IllegalStateException("Account locked. Try again in " + secs + " seconds");
            }
            if (!acc.checkPassword(password)) {
                acc.setFailedAttempts(acc.getFailedAttempts() + 1);
                if (acc.getFailedAttempts() >= Config.MAX_LOGIN_ATTEMPTS) {
                    acc.setLockedUntil(now + Config.LOCKOUT_MILLIS);
                    acc.setFailedAttempts(0);
                    saveAll();                               // lockout survives a restart
                    log("SECURITY: " + accNo + " locked after 3 wrong passwords");
                    throw new IllegalStateException("Too many attempts. Account locked for 1 minute");
                }
                throw new IllegalArgumentException("Wrong password");
            }
            acc.setFailedAttempts(0);
        }
        if (acc.isFrozen()) throw new IllegalStateException("Account is frozen. Contact the bank");

        String token = UUID.randomUUID().toString();
        synchronized (sessions) { sessions.put(token, accNo); }
        if (cb != null) {
            synchronized (clientCallbacks) { clientCallbacks.put(accNo, cb); }
        }
        log("LOGIN: " + accNo + " from " + clientHost());
        return token;
    }

    @Override
    public void logout(String token) throws RemoteException {
        String accNo;
        synchronized (sessions) { accNo = sessions.remove(token); }
        if (accNo != null) {
            synchronized (clientCallbacks) { clientCallbacks.remove(accNo); }
            log("LOGOUT: " + accNo);
        }
    }

    @Override
    public double getBalance(String token) throws RemoteException {
        return accountFor(token).getBalance();
    }

    @Override
    public void deposit(String token, double amount) throws RemoteException {
        Account acc = accountFor(token);
        acc.deposit(amount);
        afterChange(acc);
    }

    @Override
    public void withdraw(String token, double amount) throws RemoteException {
        Account acc = accountFor(token);
        acc.withdraw(amount);
        afterChange(acc);
    }

    @Override
    public void transfer(String token, String toAccNo, double amount) throws RemoteException {
        Account from = accountFor(token);
        Account to = findAccount(toAccNo);
        if (from == to) throw new IllegalArgumentException("Cannot transfer to the same account");
        if (to.isFrozen()) throw new IllegalStateException("Receiver account is frozen");

        // DEADLOCK PREVENTION (lock ordering, like MarksTransfer in Lab 6):
        // always lock the smaller account number first.
        // A->B and B->A at the same time would otherwise each hold one lock and wait forever.
        Account first  = from.getAccountNo().compareTo(to.getAccountNo()) < 0 ? from : to;
        Account second = (first == from) ? to : from;

        synchronized (first) {
            synchronized (second) {
                from.transferOut(amount, to.getAccountNo());
                to.transferIn(amount, from.getAccountNo());
            }
        }

        // callbacks AFTER releasing the locks (network calls can be slow)
        notifyClient(to.getAccountNo(), String.format("You received $%.2f from %s (%s)",
                amount, from.getOwnerName(), from.getAccountNo()));
        afterChange(from);
        afterChange(to);
    }

    @Override
    public void scheduleWithdraw(String token, double amount) throws RemoteException {
        Account acc = accountFor(token);
        // runs in the background; waits (wait/notifyAll) until there's enough money
        pool.execute(() -> {
            try {
                acc.waitAndWithdraw(amount);
                notifyClient(acc.getAccountNo(),
                        String.format("Scheduled withdrawal of $%.2f completed", amount));
                afterChange(acc);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                notifyClient(acc.getAccountNo(), "Scheduled withdrawal failed: " + e.getMessage());
            }
        });
        log("SCHEDULED: " + acc.getAccountNo() + " waiting to withdraw $" + amount);
    }

    @Override
    public List<Transaction> getHistory(String token) throws RemoteException {
        return accountFor(token).getHistory();
    }

    // ===================== ADMIN METHODS =====================

    @Override
    public List<AccountInfo> getAllAccounts(String adminPass) throws RemoteException {
        checkAdmin(adminPass);
        List<AccountInfo> list = new ArrayList<>();
        Set<String> online;
        synchronized (clientCallbacks) { online = new HashSet<>(clientCallbacks.keySet()); }
        synchronized (accounts) {
            for (Account a : accounts.values()) {
                list.add(new AccountInfo(a.getAccountNo(), a.getOwnerName(), a.getBalance(),
                        a.isFrozen(), online.contains(a.getAccountNo())));
            }
        }
        list.sort(Comparator.comparing(AccountInfo::getAccountNo));
        return list;
    }

    @Override
    public void createAccount(String adminPass, String name, String password) throws RemoteException {
        checkAdmin(adminPass);
        Account a = addAccount(name, password, 0);
        log("ADMIN: created account " + a.getAccountNo() + " for " + name);
        saveAll();
    }

    @Override
    public void freezeAccount(String adminPass, String accNo) throws RemoteException {
        checkAdmin(adminPass);
        Account acc = findAccount(accNo);
        acc.setFrozen(!acc.isFrozen());               // toggles freeze / unfreeze
        notifyClient(accNo, acc.isFrozen() ? "Your account has been frozen by the bank"
                                           : "Your account has been unfrozen");
        log("ADMIN: " + accNo + (acc.isFrozen() ? " frozen" : " unfrozen"));
        saveAll();
    }

    @Override
    public void registerAdmin(String adminPass, AdminCallback cb) throws RemoteException {
        checkAdmin(adminPass);
        synchronized (adminCallbacks) { adminCallbacks.add(cb); }
        log("ADMIN connected from " + clientHost());
    }

    // ===================== FOR AHMAD'S TCP STATEMENT SERVER =====================

    /** Not remote: called directly by StatementServer on the server side. */
    public List<Transaction> getHistoryFor(String accNo) {
        return findAccount(accNo).getHistory();
    }

    /** Lets the statement server check the client's session before sending a statement. */
    public String accountNoForToken(String token) {
        synchronized (sessions) { return sessions.get(token); }
    }

    // ===================== HELPERS =====================

    private Account addAccount(String name, String password, double balance) {
        synchronized (accounts) {
            String accNo = "ACC" + (nextAccountNumber++);
            Account a = new Account(accNo, name, password, balance);
            accounts.put(accNo, a);
            return a;
        }
    }

    private Account findAccount(String accNo) {
        Account a;
        synchronized (accounts) { a = accounts.get(accNo); }
        if (a == null) throw new IllegalArgumentException("Account " + accNo + " not found");
        return a;
    }

    private Account accountFor(String token) {
        String accNo;
        synchronized (sessions) { accNo = sessions.get(token); }
        if (accNo == null) throw new IllegalStateException("Not logged in");
        return findAccount(accNo);
    }

    private void checkAdmin(String pass) {
        if (!Config.ADMIN_PASSWORD.equals(pass)) throw new SecurityException("Wrong admin password");
    }

    /** Saves all accounts to bank.dat (copy taken under the lock, file written outside it). */
    private void saveAll() {
        Map<String, Account> copy;
        int next;
        synchronized (accounts) {
            copy = new HashMap<>(accounts);
            next = nextAccountNumber;
        }
        Storage.save(copy, next);
    }

    /** Called after every successful change: notify admins, save to file. */
    private void afterChange(Account acc) {
        List<Transaction> h = acc.getHistory();
        if (!h.isEmpty()) notifyAdmins(h.get(h.size() - 1));
        saveAll();
    }

    private void notifyClient(String accNo, String message) {
        ClientCallback cb;
        synchronized (clientCallbacks) { cb = clientCallbacks.get(accNo); }
        if (cb == null) return;                                   // user not online
        try {
            cb.notify(message);
        } catch (RemoteException e) {
            // client crashed or disconnected: remove its dead callback (self-healing)
            synchronized (clientCallbacks) { clientCallbacks.remove(accNo); }
            log("Removed dead callback for " + accNo);
        }
    }

    private void notifyAdmins(Transaction t) {
        List<AdminCallback> copy;
        synchronized (adminCallbacks) { copy = new ArrayList<>(adminCallbacks); }
        for (AdminCallback cb : copy) {
            try {
                cb.onTransaction(t);
            } catch (RemoteException e) {
                synchronized (adminCallbacks) { adminCallbacks.remove(cb); }
            }
        }
    }

    private String clientHost() {
        try {
            return RemoteServer.getClientHost();                  // IP of the calling client
        } catch (ServerNotActiveException e) {
            return "local";
        }
    }

    private void log(String msg) {
        System.out.println("[" + java.time.LocalTime.now().withNano(0) + "] " + msg);
    }
}
