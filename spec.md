
# Cybersecurity Training Simulator

## Software Requirements Specification (SRS)

### 1. Introduction

#### 1.1 Purpose

The purpose of the Cybersecurity Training Simulator is to provide users with an interactive and beginner-friendly environment for learning cybersecurity concepts. Users will complete simulated cybersecurity scenarios, make decisions, receive feedback, earn scores, and track their progress.

The system will focus on cybersecurity education rather than performing attacks against real computer systems.

#### 1.2 Project Scope

The Cybersecurity Training Simulator will be a web-based application that allows users to:

* Create an account and log in.
* Select cybersecurity training labs.
* Complete interactive cybersecurity scenarios.
* Submit answers or security decisions.
* Receive immediate feedback.
* Earn points based on their performance.
* View completed labs and previous scores.
* Track overall cybersecurity training progress.
* Allow administrators to create and manage training scenarios.

Future versions may support advanced cybersecurity labs, multiplayer activities, AI-generated scenarios, or integration with platforms such as Roblox.

---

# 2. System Users

### 2.1 Student/User

A student or general user completes cybersecurity labs and tracks training progress.

### 2.2 Administrator

An administrator manages cybersecurity labs, questions, scenarios, and user content.

---

# 3. Functional Requirements

### FR-1: User Registration

The system shall allow a new user to create an account.

### FR-2: User Login

The system shall allow registered users to securely log into the application.

### FR-3: View Available Labs

The system shall display a list of cybersecurity labs available to the user.

### FR-4: Start a Lab

The system shall allow a user to select and begin a cybersecurity lab.

### FR-5: Display Scenario

The system shall display the cybersecurity situation, instructions, and available actions or answers.

### FR-6: Submit Response

The system shall allow a user to submit a response to a cybersecurity scenario.

### FR-7: Evaluate Response

The system shall use Java application logic to determine whether the user's response is correct.

### FR-8: Provide Feedback

The system shall provide an explanation after the user submits a response.

### FR-9: Calculate Score

The system shall calculate the user's score based on correct and incorrect responses.

### FR-10: Store Results

The system shall store completed lab results in the database.

### FR-11: View Progress

The system shall allow users to view their previous scores, completed labs, and overall progress.

### FR-12: Administrator Lab Management

The system shall allow administrators to create, edit, and remove cybersecurity labs.

---

# 4. Initial Cybersecurity Labs

The first release may include:

1. Phishing Email Identification
2. Suspicious URL Identification
3. Password Security
4. Multi-Factor Authentication Decisions
5. Social Engineering Awareness
6. Basic Network Security
7. Security Log Analysis
8. Incident Response Decision Making

More advanced labs can be added in later releases.

---

# 5. User Stories

### User Story 1 – Selecting a Lab

As a cybersecurity student, when I log into the simulator, I want to view available cybersecurity labs so that I can select a topic to practice.

### User Story 2 – Phishing Detection

As a cybersecurity student, when I receive a simulated email, I want to determine whether the message is legitimate or phishing so that I can improve my ability to recognize malicious emails.

### User Story 3 – Immediate Feedback

As a student, when I submit an answer during a cybersecurity lab, I want to receive immediate feedback so that I understand why my decision was correct or incorrect.

### User Story 4 – Score Tracking

As a student, when I complete a cybersecurity lab, I want my score to be saved so that I can monitor my progress over time.

### User Story 5 – Progress Dashboard

As a student, when I access my dashboard, I want to see completed labs and previous scores so that I know which cybersecurity areas I need to improve.

### User Story 6 – Lab Administration

As an administrator, when I manage the simulator, I want to create and modify cybersecurity scenarios so that new training content can be added without rebuilding the application.

---

# 6. Example Use Case

## Use Case: Complete a Phishing Identification Lab

**Primary Actor:** User

**Precondition:**
The user is logged into the application.

**Trigger:**
The user selects the Phishing Identification Lab.

**Main Flow:**

1. The system retrieves the phishing lab from the database.
2. The system displays a simulated email.
3. The user examines the sender, links, message, and other indicators.
4. The user selects "Phishing" or "Legitimate."
5. The frontend sends the response to the Spring Boot REST API.
6. Java application logic evaluates the response.
7. The system calculates points.
8. The system displays an explanation.
9. The user's result is stored in the database.
10. The next scenario is displayed.
11. After the final scenario, the system displays the user's total score.

**Alternative Flow:**
If the user exits the lab before finishing, the system may save the user's current progress.

**Postcondition:**
The user's completed lab and score are stored in the database.

---

# 7. Nonfunctional Requirements

### NFR-1: Usability

The interface should be simple enough for users without advanced cybersecurity knowledge.

### NFR-2: Performance

Normal API requests should return results quickly under typical classroom usage.

### NFR-3: Security

Passwords shall not be stored as plain text.

### NFR-4: Maintainability

The system should use a modular architecture so that additional cybersecurity labs can be added later.

### NFR-5: Compatibility

The application should function in modern desktop and mobile web browsers.

### NFR-6: Reliability

Completed user scores should remain stored after the user logs out.

### NFR-7: Safety

Cybersecurity scenarios shall operate in a controlled or simulated environment and shall not require attacks against real external systems.

---

# 8. Proposed Technology Stack

**Programming Language:** Java

**Backend Framework:** Spring Boot

**API Architecture:** REST API using Spring Web

**Database:** MySQL or PostgreSQL

**Database Integration:** Spring Data JPA / Hibernate

**Frontend:** HTML, CSS, and JavaScript

**Data Format:** JSON

**Authentication:** Spring Security

**Testing:** JUnit and Mockito

**API Testing:** Postman

**Version Control:** Git and GitHub

**Project Management:** Scrum

Future versions may use React, Docker, cloud hosting, virtual lab environments, artificial intelligence APIs, or Roblox integration.

---

# 9. Preliminary Database Entities

### User

* userId
* username
* email
* passwordHash
* role

### Lab

* labId
* title
* description
* difficulty
* category

### Scenario

* scenarioId
* labId
* scenarioText
* scenarioType
* explanation

### Answer

* answerId
* scenarioId
* answerText
* correct

### Attempt

* attemptId
* userId
* labId
* score
* startTime
* completionTime

### UserResponse

* responseId
* attemptId
* scenarioId
* selectedAnswerId
* correct

---

# 10. Preliminary REST API Requirements

The backend should provide REST API endpoints similar to:

`POST /api/auth/register`
Creates a new user.

`POST /api/auth/login`
Authenticates a user.

`GET /api/labs`
Returns available cybersecurity labs.

`GET /api/labs/{id}`
Returns information about a specific lab.

`GET /api/labs/{id}/scenarios`
Returns scenarios associated with a lab.

`POST /api/attempts`
Starts a lab attempt.

`POST /api/attempts/{id}/responses`
Submits a user's response to a scenario.

`POST /api/attempts/{id}/complete`
Completes the lab and calculates the final score.

`GET /api/users/{id}/progress`
Returns the user's training history and progress.

---

# 11. High-Level System Architecture

User
↓
Web Browser
↓
HTML / CSS / JavaScript
↓
REST API
↓
Spring Boot
↓
Java Business Logic
↓
Spring Data JPA / Hibernate
↓
MySQL/PostgreSQL Database

---

# 12. Initial MVP

The minimum viable product should include:

* User registration/login
* Lab selection screen
* At least three cybersecurity labs
* Multiple scenarios within each lab
* Answer submission
* Java-based scoring
* Immediate educational feedback
* Database storage
* Progress tracking
* Basic administrator lab management

Additional features should be developed only after the core simulator is functioning successfully.
