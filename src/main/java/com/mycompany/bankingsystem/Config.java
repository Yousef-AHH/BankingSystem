/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bankingsystem;

/**
 *
 * @author yousefelarabielazzouzi
 */
public class Config {
    public static final int RMI_PORT = 1099;
    public static final String SERVICE_NAME = "BankService";

    public static final int TCP_STATEMENT_PORT = 5000;
    public static final int UDP_DISCOVERY_PORT = 6000;
    public static final int UDP_RATE_PORT = 6001;

    public static final String DISCOVERY_REQUEST = "WHERE_IS_BANK";
    public static final String ADMIN_PASSWORD = "admin123";
    public static final double BIG_TRANSACTION_LIMIT = 1000.0;
    public static final int MAX_LOGIN_ATTEMPTS = 3;
    public static final long LOCKOUT_MILLIS = 60_000;

    private Config() {} // no objects, constants only
}