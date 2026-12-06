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
import java.rmi.server.UnicastRemoteObject;

/**
 * The admin's callback object. The SERVER calls onTransaction() every time
 * money moves, so the admin sees a live feed without asking (no polling).
 *
 * Note for the JavaFX version: this method runs on an RMI thread, not the
 * JavaFX thread, so any screen update must go inside Platform.runLater(...).
 */
public class AdminCallbackImpl extends UnicastRemoteObject implements AdminCallback {

    public AdminCallbackImpl() throws RemoteException {
        super();
    }

    @Override
    public void onTransaction(Transaction t) throws RemoteException {
        if (t.getAmount() >= Config.BIG_TRANSACTION_LIMIT) {
            System.out.println("\n!!! ALERT - BIG TRANSACTION: " + t.getAccountNo() + " | " + t);
        } else {
            System.out.println("\n[LIVE] " + t.getAccountNo() + " | " + t);
        }
    }
}
