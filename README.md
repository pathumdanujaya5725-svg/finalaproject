# Chillzy Clothing Shop Management System

A desktop management application for **Chillzy** clothing shop built with **JavaFX**, **Maven**, and **MySQL**, including FXML views, CSS themes, JasperReports receipt support (`receipt.jasper`), and receipt PDF output.

## Features

* **Authentication & Access:** Login, registration, session management, and role-based access control
* **Catalog & Inventory:** Categories, products, product search, stock/inventory tracking, and supplier deliveries
* **Sales, Orders & Returns:** Order management, payments, return/exchange handling, service requests, and receipt printing
* **People & Settings:** Customer management, employee management, supplier management, theme switching, and settings

## Tech Stack

* **UI:** JavaFX (`.fxml` views and `.css` stylesheets)
* **Build Tool:** Apache Maven (`pom.xml`)
* **Database & Reporting:** MySQL (`DBConnection`) and JasperReports (`reports/receipt.jasper`)
* **IDE:** Apache NetBeans (`nbactions.xml`)

## Setup Guide

### 1. Prerequisites

* **JDK** (compatible with your JavaFX / Maven configuration in `pom.xml`)
* **Apache Maven** (or bundled Maven inside NetBeans)
* **MySQL Server** running locally or on your target host

### 2. MySQL Database Setup

1. Start your **MySQL** server.
2. Create the database schema required by the project and import your tables/data.
3. Update database connection details (URL, username, password) in `DBConnection.java` (`src/main/java/lk/ijse/chillzy/DBConnection.java` or `DBConnection/`).

### 3. Build & Run

Using Maven in a terminal from the project root (`Chillzy`):

```bash
mvn clean javafx:run
