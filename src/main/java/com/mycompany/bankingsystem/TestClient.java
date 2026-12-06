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
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Scanner;

public class TestClient {

    // Simple callback: just prints what the server sends
    static class PrintCallback extends UnicastRemoteObject implements ClientCallback {
        PrintCallback() throws RemoteException { super(); }
        @Override
        public void notify(String message) {
            System.out.println("\n*** NOTIFICATION: " + message + " ***");
        }
    }

    public static void main(String[] args) {
        try (Scanner in = new Scanner(System.in)) {
            System.out.print("Server IP (Enter = localhost): ");
            String host = in.nextLine().trim();
            if (host.isEmpty()) host = "localhost";

            // needed so the SERVER can call our callback when we're on another laptop
            System.setProperty("java.rmi.server.hostname", ServerMain.findLanIp());

            // look up the remote object by its URL, then cast the stub to the interface
            BankService bank = (BankService) Naming.lookup(
                    "rmi://" + host + ":" + Config.RMI_PORT + "/" + Config.SERVICE_NAME);

            PrintCallback callback = new PrintCallback();
            String token = null;
            while (token == null) {
                System.out.print("Account no (ACC1001 / ACC1002): ");
                String acc = in.nextLine().trim();
                System.out.print("Password: ");
                String pass = in.nextLine().trim();
                try {
                    token = bank.login(acc, pass, callback);
                    System.out.println("Logged in!");
                } catch (RuntimeException e) {
                    System.out.println("Login failed: " + e.getMessage());
                }
            }

            while (true) {
                System.out.println("\n1) Balance  2) Deposit  3) Withdraw  4) Transfer  5) History  6) Scheduled withdraw  0) Logout");
                String choice = in.nextLine().trim();
                try {
                    switch (choice) {
                        case "1" -> System.out.printf("Balance: $%.2f%n", bank.getBalance(token));
                        case "2" -> { System.out.print("Amount: "); bank.deposit(token, Double.parseDouble(in.nextLine())); System.out.println("Done"); }
                        case "3" -> { System.out.print("Amount: "); bank.withdraw(token, Double.parseDouble(in.nextLine())); System.out.println("Done"); }
                        case "4" -> {
                            System.out.print("To account: "); String to = in.nextLine().trim();
                            System.out.print("Amount: "); double amt = Double.parseDouble(in.nextLine());
                            bank.transfer(token, to, amt); System.out.println("Done");
                        }
                        case "5" -> bank.getHistory(token).forEach(System.out::println);
                        case "6" -> { System.out.print("Amount: "); bank.scheduleWithdraw(token, Double.parseDouble(in.nextLine())); System.out.println("Scheduled, waiting for funds"); }
                        case "0" -> { bank.logout(token); System.out.println("Bye"); System.exit(0); }
                        default -> System.out.println("Invalid choice");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Error: enter a valid number");
                } catch (RemoteException e) {
                    System.out.println("Connection problem: " + e.getMessage());
                } catch (RuntimeException e) {
                    System.out.println("Error: " + e.getMessage());   // e.g. Insufficient balance
                }
            }
        } catch (Exception e) {
            System.out.println("Client Exception: " + e);
        }
    }
}
