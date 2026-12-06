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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String type;          // DEPOSIT, WITHDRAW, TRANSFER_IN, TRANSFER_OUT
    private final String accountNo;     // account this record belongs to
    private final String otherAccountNo;// the other side of a transfer (null otherwise)
    private final double amount;
    private final double balanceAfter;
    private final LocalDateTime time;

    public Transaction(String type, String accountNo, String otherAccountNo,
                       double amount, double balanceAfter) {
        this.type = type;
        this.accountNo = accountNo;
        this.otherAccountNo = otherAccountNo;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.time = LocalDateTime.now();
    }

    public String getType() { return type; }
    public String getAccountNo() { return accountNo; }
    public String getOtherAccountNo() { return otherAccountNo; }
    public double getAmount() { return amount; }
    public double getBalanceAfter() { return balanceAfter; }
    public LocalDateTime getTime() { return time; }

    @Override
    public String toString() {
        String when = time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String other = (otherAccountNo == null) ? "" : " (" + otherAccountNo + ")";
        return String.format("%s | %-12s%s | $%.2f | balance: $%.2f",
                when, type, other, amount, balanceAfter);
    }
}