/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

public class Storage {

    private static final File FILE = new File("bank.dat");
    private static final File TEMP = new File("bank.dat.tmp");

    /** Saves all accounts + the next account number. synchronized: only one save at a time. */
    public static synchronized void save(Map<String, Account> accounts, int nextAccountNumber) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(TEMP))) {
            out.writeInt(nextAccountNumber);
            out.writeObject(new HashMap<>(accounts));
        } catch (IOException e) {
            System.err.println("Save failed: " + e.getMessage());
            return;
        }
        try {
            // write to a temp file first, then replace: a crash mid-save never corrupts bank.dat
            Files.move(TEMP.toPath(), FILE.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Save failed: " + e.getMessage());
        }
    }

    /** Result of loading: the accounts and the counter. */
    public static class Data {
        public final Map<String, Account> accounts;
        public final int nextAccountNumber;
        Data(Map<String, Account> a, int n) { accounts = a; nextAccountNumber = n; }
    }

    /** Returns null if there is no saved file yet (first run). */
    @SuppressWarnings("unchecked")
    public static synchronized Data load() {
        if (!FILE.exists()) return null;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(FILE))) {
            int next = in.readInt();
            Map<String, Account> accounts = (Map<String, Account>) in.readObject();
            return new Data(accounts, next);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Could not load bank.dat, starting fresh: " + e.getMessage());
            return null;
        }
    }
}
