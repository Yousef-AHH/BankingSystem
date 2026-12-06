/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
import java.rmi.Naming;
import java.util.List;
import java.util.Scanner;

/**
 * Admin (teller) app: lists accounts, creates and freezes accounts,
 * and receives a live transaction feed.
 */
public class AdminConsole {

    public static void main(String[] args) {
        try (Scanner in = new Scanner(System.in)) {
            System.out.print("Server IP (Enter = localhost): ");
            String host = in.nextLine().trim();
            if (host.isEmpty()) host = "localhost";

            // so the server can reach our callback when we're on another laptop
            System.setProperty("java.rmi.server.hostname", ServerMain.findLanIp());

            // look up the remote object by its URL, then cast the stub to the interface
            BankService bank = (BankService) Naming.lookup(
                    "rmi://" + host + ":" + Config.RMI_PORT + "/" + Config.SERVICE_NAME);

            // admin login: keep asking until the password is right
            String adminPass = null;
            AdminCallbackImpl callback = new AdminCallbackImpl();
            while (adminPass == null) {
                System.out.print("Admin password: ");
                String p = in.nextLine().trim();
                try {
                    bank.registerAdmin(p, callback);     // also starts the live feed
                    adminPass = p;
                    System.out.println("Admin connected. Live transactions will appear below.");
                } catch (SecurityException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }

            while (true) {
                System.out.println("\n===== ADMIN MENU =====");
                System.out.println("1) List all accounts");
                System.out.println("2) Create account");
                System.out.println("3) Freeze / unfreeze account");
                System.out.println("0) Exit");
                String choice = in.nextLine().trim();

                try {
                    switch (choice) {
                        case "1" -> {
                            List<AccountInfo> list = bank.getAllAccounts(adminPass);
                            System.out.println("--- " + list.size() + " accounts ---");
                            for (AccountInfo a : list) System.out.println(a);
                        }
                        case "2" -> {
                            System.out.print("Owner name: ");
                            String name = in.nextLine().trim();
                            System.out.print("Password for the new account: ");
                            String pass = in.nextLine().trim();
                            if (name.isEmpty() || pass.isEmpty()) {
                                System.out.println("Error: name and password can't be empty");
                            } else {
                                bank.createAccount(adminPass, name, pass);
                                System.out.println("Account created. Use option 1 to see its number.");
                            }
                        }
                        case "3" -> {
                            System.out.print("Account number: ");
                            String acc = in.nextLine().trim();
                            bank.freezeAccount(adminPass, acc);
                            System.out.println("Done (freeze status toggled).");
                        }
                        case "0" -> {
                            System.out.println("Bye");
                            System.exit(0);
                        }
                        default -> System.out.println("Invalid choice");
                    }
                } catch (java.rmi.RemoteException e) {
                    System.out.println("Connection problem: " + e.getMessage());
                } catch (RuntimeException e) {
                    System.out.println("Error: " + e.getMessage());   // e.g. account not found
                }
            }
        } catch (Exception e) {
            System.err.println("Could not connect to the bank server: " + e.getMessage());
        }
    }
}
