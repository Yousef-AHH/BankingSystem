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

public interface AdminCallback extends Remote {
    void onTransaction(Transaction t) throws RemoteException;   // live feed + big-amount alerts
}

// common/Transaction.java, common/AccountInfo.java  -> implement Serializable
// common/Config.java -> RMI_PORT=1099, TCP_STATEMENT_PORT=5000, UDP_DISCOVERY_PORT=6000, UDP_RATE_PORT=6001
