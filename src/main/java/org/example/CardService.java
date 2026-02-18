package org.example;

public interface CardService {
    CardStatus checkStatus(String cardId);
    double getBalance(String cardId);
    void withdraw(String cardId, double amount);
}