/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */


import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface BankService extends Remote {
    // customer
    String login(String accNo, String password, ClientCallback cb) throws RemoteException; // returns session token
    void logout(String token) throws RemoteException;
    double getBalance(String token) throws RemoteException;
    void deposit(String token, double amount) throws RemoteException;
    void withdraw(String token, double amount) throws RemoteException;
    void transfer(String token, String toAccNo, double amount) throws RemoteException;
    void scheduleWithdraw(String token, double amount) throws RemoteException;
    List<Transaction> getHistory(String token) throws RemoteException;

    // admin
    List<AccountInfo> getAllAccounts(String adminPass) throws RemoteException;
    void createAccount(String adminPass, String name, String password) throws RemoteException;
    void freezeAccount(String adminPass, String accNo) throws RemoteException;
    void registerAdmin(String adminPass, AdminCallback cb) throws RemoteException;
}
