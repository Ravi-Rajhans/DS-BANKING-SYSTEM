package bankmanagementsystem;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        boolean forceInMemory = args.length > 0 && "--in-memory".equalsIgnoreCase(args[0]);
        BankService bankService = createBankService(forceInMemory);

        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== BANK MANAGEMENT SYSTEM =====");
            System.out.println("1. Create New Bank Account");
            System.out.println("2. View Account Details");
            System.out.println("3. Deposit Money");
            System.out.println("4. Withdraw Money");
            System.out.println("5. Transfer Money");
            System.out.println("6. View Transaction History");
            System.out.println("7. Check Balance");
            System.out.println("8. View All Accounts");
            System.out.println("9. Exit");

            int choice = readInt(sc, "Enter your choice: ");

            switch (choice) {
                case 1:
                    createAccountFlow(sc, bankService);
                    break;
                case 2: {
                    BankAccount account = promptForAccount(sc, bankService);
                    if (account != null) {
                        System.out.println("Name: " + account.getAccountHolder());
                        System.out.println("Account Number: " + account.getAccountNumber());
                        System.out.println("Balance: ₹" + account.getBalance());
                    }
                    break;
                }
                case 3: {
                    long accountNumber = readLong(sc, "Enter account number: ");
                    double deposit = readDouble(sc, "Enter deposit amount: ");
                    System.out.println(bankService.deposit(accountNumber, deposit).getMessage());
                    break;
                }
                case 4: {
                    long accountNumber = readLong(sc, "Enter account number: ");
                    double withdraw = readDouble(sc, "Enter withdrawal amount: ");
                    System.out.println(bankService.withdraw(accountNumber, withdraw).getMessage());
                    break;
                }
                case 5: {
                    long fromAccount = readLong(sc, "Enter source account number: ");
                    long toAccount = readLong(sc, "Enter destination account number: ");
                    double amount = readDouble(sc, "Enter transfer amount: ");
                    System.out.println(bankService.transfer(fromAccount, toAccount, amount).getMessage());
                    break;
                }
                case 6:
                    viewTransactionHistoryFlow(sc, bankService);
                    break;
                case 7: {
                    BankAccount account = promptForAccount(sc, bankService);
                    if (account != null) {
                        System.out.println("Balance: ₹" + account.getBalance());
                    }
                    break;
                }
                case 8:
                    listAllAccounts(bankService);
                    break;
                case 9:
                    System.out.println("Thank you!");
                    sc.close();
                    return;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    private static BankService createBankService(boolean forceInMemory) {
        if (!forceInMemory) {
            try {
                DatabaseConnection.initializeSchema();
                return new BankService(true);
            } catch (SQLException e) {
                System.out.println("MySQL unavailable (" + e.getMessage()
                        + "). Running in In-Memory Demo Mode.");
            }
        }
        BankService memoryService = new BankService(false);
        memoryService.seedDemoAccounts();
        return memoryService;
    }

    private static void createAccountFlow(Scanner sc, BankService bankService) {
        System.out.print("Enter account holder name: ");
        String name = sc.nextLine();
        double initialDeposit = readDouble(sc, "Enter initial deposit amount: ");

        try {
            BankAccount account = bankService.createAccount(name, initialDeposit);
            System.out.println("Account created successfully!");
            System.out.println("Account Holder: " + account.getAccountHolder());
            System.out.println("Account Number: " + account.getAccountNumber());
            System.out.println("Initial Balance: ₹" + account.getBalance());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void viewTransactionHistoryFlow(Scanner sc, BankService bankService) {
        BankAccount account = promptForAccount(sc, bankService);
        if (account == null) {
            return;
        }
        try {
            List<Transaction> history = bankService.getTransactionHistory(account.getAccountNumber());
            if (history.isEmpty()) {
                System.out.println("No transactions found for this account.");
                return;
            }
            System.out.println("--- Transaction History for " + account.getAccountNumber()
                    + " (" + account.getAccountHolder() + ") ---");
            for (Transaction tx : history) {
                System.out.println(tx);
            }
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    private static BankAccount promptForAccount(Scanner sc, BankService bankService) {
        long accountNumber = readLong(sc, "Enter account number: ");
        try {
            BankAccount account = bankService.findAccount(accountNumber);
            if (account == null) {
                System.out.println("Account not found!");
            }
            return account;
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    private static void listAllAccounts(BankService bankService) {
        try {
            List<BankAccount> accounts = bankService.getAllAccounts();
            if (accounts.isEmpty()) {
                System.out.println("No accounts found.");
                return;
            }
            System.out.println("--- All Accounts ---");
            for (BankAccount acc : accounts) {
                System.out.println(acc.getAccountNumber() + " | " + acc.getAccountHolder() + " | Balance: ₹" + acc.getBalance());
            }
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static long readLong(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Long.parseLong(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid account number.");
            }
        }
    }

    private static double readDouble(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                double value = Double.parseDouble(line);
                if (Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // Prompt again on invalid input.
            }
            System.out.println("Please enter a valid numeric amount.");
        }
    }
}
