/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.io.Serializable;

public class AccountInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String accountNo;
    private final String ownerName;
    private final double balance;
    private final boolean frozen;
    private final boolean online;

    public AccountInfo(String accountNo, String ownerName, double balance,
                       boolean frozen, boolean online) {
        this.accountNo = accountNo;
        this.ownerName = ownerName;
        this.balance = balance;
        this.frozen = frozen;
        this.online = online;
    }

    public String getAccountNo() { return accountNo; }
    public String getOwnerName() { return ownerName; }
    public double getBalance() { return balance; }
    public boolean isFrozen() { return frozen; }
    public boolean isOnline() { return online; }

    @Override
    public String toString() {
        return String.format("%s - %s - $%.2f%s%s", accountNo, ownerName, balance,
                frozen ? " [FROZEN]" : "", online ? " [ONLINE]" : "");
    }
}
