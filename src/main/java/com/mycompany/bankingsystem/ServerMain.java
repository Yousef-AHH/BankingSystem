/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.util.Enumeration;

public class ServerMain {

    public static void main(String[] args) {
        try {
            // 1. Tell RMI which IP to put inside the stubs it gives to clients.
            //    Must be set BEFORE creating any remote object.
            String ip = findLanIp();
            System.setProperty("java.rmi.server.hostname", ip);

            // 2. Create the remote object (extends UnicastRemoteObject, so it is exported here)
            BankServiceImpl bank = new BankServiceImpl();

            // 3. Start the RMI registry inside this program, then store the object under a name
            LocateRegistry.createRegistry(Config.RMI_PORT);
            Naming.rebind("rmi://localhost:" + Config.RMI_PORT + "/" + Config.SERVICE_NAME, bank);

            System.out.println("=====================================");
            System.out.println(" SecureBank server running");
            System.out.println(" IP:   " + ip);
            System.out.println(" RMI:  rmi://" + ip + ":" + Config.RMI_PORT + "/" + Config.SERVICE_NAME);
            System.out.println("=====================================");

            // 4. Ahmad's servers, uncomment when his classes are ready
            // new Thread(new StatementServer(bank)).start();   // TCP statements
            // new Thread(new DiscoveryServer(ip)).start();     // UDP discovery
            // new Thread(new RateBroadcaster()).start();       // UDP exchange rate

            // The program stays alive on its own: RMI keeps a thread running to accept calls.
        } catch (Exception e) {
            System.out.println("Server Exception: " + e);
            e.printStackTrace();
        }
    }

    /**
     * Temporary: picks the first real (non-loopback, IPv4) address.
     * Replace with Ahmad's NetworkUtil when it's ready.
     */
    static String findLanIp() throws Exception {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface ni = interfaces.nextElement();
            if (ni.isLoopback() || !ni.isUp() || ni.isVirtual()) continue;
            Enumeration<InetAddress> addrs = ni.getInetAddresses();
            while (addrs.hasMoreElements()) {
                InetAddress a = addrs.nextElement();
                if (a instanceof Inet4Address) return a.getHostAddress();
            }
        }
        return InetAddress.getLocalHost().getHostAddress();   // fallback
    }
}
