# Bank Management System

A Java banking application featuring both a **Console CLI** and a **Java Swing GUI**, backed by **MySQL** via JDBC.

## Features
- **Dashboard**: Total accounts, balance, total transactions, Money Flow chart, Wallet card, and Recent Activity
- **Account**: Create, update, delete, and search accounts with auto-generated 14-digit account numbers (`21000000000001+`)
- **Customer**: Customer registration and details management
- **Banking**: Deposit, withdraw, and atomic money transfers
- **ATM**: 4-digit PIN generation, PIN change, and PIN verification
- **Transactions**: Mini statement (latest 5) and full searchable/filterable transaction history
- **Loans**: Loan application, status tracking, and Admin approval/rejection with automatic disbursal
- **Admin**: Admin login, logout, and customer/account/loan management
- **Reports**: Daily and monthly transaction summary reports
- **Security**: Salted SHA-256 password and PIN hashing with account verification

## Project Structure
```text
├── lib/
│   └── mysql-connector-j-9.7.0.jar
├── sql/
│   └── schema.sql
├── src/bankmanagementsystem/
│   ├── AccountManagePanel.java
│   ├── BankAccount.java
│   ├── BankGuiMain.java
│   ├── BankService.java
│   ├── Customer.java
│   ├── DashboardPanel.java
│   ├── DatabaseConnection.java
│   ├── InMemoryBankStore.java
│   ├── Loan.java
│   ├── LoginPanel.java
│   ├── Main.java
│   ├── OperationResult.java
│   ├── ReportsPanel.java
│   ├── ReportSummary.java
│   ├── SecurityUtil.java
│   ├── ServicesPanel.java
│   ├── Transaction.java
│   └── UiStyle.java
├── test/bankmanagementsystem/
│   └── BankSystemTest.java
├── db.properties.example
└── .gitignore
```

## Prerequisites
- Java JDK 17 or later (tested on JDK 21)
- MySQL Server 8.0+

## Database Setup
1. Copy `db.properties.example` to `db.properties` and set your MySQL username and password:
   ```properties
   db.url=jdbc:mysql://localhost:3306/bank_management_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=root
   db.password=YOUR_PASSWORD
   ```
   *(Alternatively, set `DB_URL`, `DB_USER`, and `DB_PASSWORD` environment variables.)*
2. Optionally run `sql/schema.sql` manually in MySQL Workbench or `mysql` CLI (the app also runs `CREATE TABLE IF NOT EXISTS` automatically at startup).

## Compile & Run (Windows PowerShell)

### Compile
```powershell
javac -encoding UTF-8 -cp "lib\mysql-connector-j-9.7.0.jar" -d out src\bankmanagementsystem\*.java
```

### Run Swing GUI
```powershell
java -cp "out;lib\mysql-connector-j-9.7.0.jar" bankmanagementsystem.BankGuiMain
```

### Run Console App
```powershell
java -cp "out;lib\mysql-connector-j-9.7.0.jar" bankmanagementsystem.Main
```

### Run Unit Tests
```powershell
javac -encoding UTF-8 -cp "out;lib\mysql-connector-j-9.7.0.jar" -d out test\bankmanagementsystem\BankSystemTest.java
java -cp "out;lib\mysql-connector-j-9.7.0.jar" bankmanagementsystem.BankSystemTest
```

## Uploading to GitHub
```powershell
git add .
git commit -m "Complete Bank Management System with MySQL and Swing GUI"
git remote add origin https://github.com/<your-username>/BankManagementSystem.git
git branch -M main
git push -u origin main
```
