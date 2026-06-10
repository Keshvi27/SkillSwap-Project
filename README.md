# Skill Swap Project

Skill Swap is a web platform that enables users to exchange skills and knowledge through mutual learning. Users can create profiles, specify skills they can offer and skills they want to learn, and get matched with compatible users through an automated skill-matching system.

## Features

* User Registration and Login
* Skill-Based Matching System
* Profile Management
* Update Skills and Learning Preferences
* Automated Match Discovery
* CSV-Based Data Storage
* Lightweight Java Backend

## Tech Stack

* Java
* HTML
* CSS
* JavaScript
* Java HTTP Server (`com.sun.net.httpserver`)
* CSV File Storage

## How It Works

1. Users create an account and log in.
2. Users enter a skill they can teach and a skill they want to learn.
3. The platform stores user information in a CSV file.
4. The matching system finds users whose skills and learning requirements complement each other.
5. Users can update their skills and preferences at any time.

## Project Structure

```text
├── Main.java
├── users.csv
├── index.html
├── style.css
├── script.js
└── assets/
```

## Installation & Setup

1. Clone the repository:

   ```bash
   git clone <repository-url>
   ```

2. Compile the Java file:

   ```bash
   javac Main.java
   ```

3. Run the server:

   ```bash
   java Main
   ```

4. Open your browser and visit:

   ```
   http://localhost:8080
   ```

## Future Enhancements

* Database Integration
* Password Encryption
* User Messaging System
* Advanced Skill Recommendations
* User Profile Pictures
* Enhanced Search and Filters

## Purpose

The goal of this platform is to encourage peer-to-peer learning by connecting people who can teach a skill with those who want to learn it, creating a collaborative learning community.
