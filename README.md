<h1 align="center">Hospital Management System</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Java-Swing-E76F00?style=flat-square" alt="Java Swing">
  <img src="https://img.shields.io/badge/Paradigm-OOP-1565C0?style=flat-square" alt="Object-oriented programming">
  <img src="https://img.shields.io/badge/Storage-Text%20files-2E7D32?style=flat-square" alt="Text file storage">
  <img src="https://img.shields.io/badge/Dependencies-None-brightgreen?style=flat-square" alt="No dependencies">
</p>

<p align="center">
  <b>A Java desktop application for a medical centre.<br>It follows a patient's visit from booking to consultation, lab tests, prescription and billing.</b>
</p>

<p align="center">
  <a href="#-overview">Overview</a> •
  <a href="#-my-part-clinical-records">My part</a> •
  <a href="#-other-screens">Other screens</a> •
  <a href="#-design">Design</a> •
  <a href="#-how-to-run">How to run</a> •
  <a href="#-team">Team</a>
</p>

---

## 📌 Overview

Four types of user share one program. Each signs in to a separate dashboard and sees only the menus for that role.

| Role | What they can do |
|---|---|
| **Admin staff** | Manage accounts, rooms, wards, rates and insurance; approve lab and scan requests; create bills |
| **Medical manager** | Set up departments, specialties and assessment types; plan doctor shifts; view reports |
| **Doctor** | Record consultations, vital signs and assessments; prescribe medicine; request tests |
| **Patient** | Register, book or change appointments, view records and bills, leave feedback |

```mermaid
flowchart LR
    A[Manager<br/>adds a shift] --> B[Admin<br/>assigns a room]
    B --> C[Patient<br/>books a slot]
    C --> D[Doctor<br/>records the visit]
    D --> E[Admin<br/>approves the lab test]
    E --> F[Doctor<br/>enters the result]
    F --> G[Admin<br/>creates the bill]
```

<p align="center"><img src="images/login.png" alt="Login screen" width="520"></p>

## 🩺 My part: clinical records

I built the doctor's side of the system: consultations, vital signs, assessments, prescriptions, and lab and imaging requests with their results.

**Consultation list.** Doctors see only their own consultations, and every clinical action starts from here.

<img src="images/doctor-consultations.png" alt="Doctor consultation list" width="100%">

<table>
<tr>
<td width="50%" align="center"><img src="images/doctor-new-consultation.png" alt="New consultation" width="100%"><br><b>New consultation</b><br>Notes and diagnosis, linked to a booked appointment</td>
<td width="50%" align="center"><img src="images/doctor-prescription.png" alt="Prescription" width="100%"><br><b>Prescription</b><br>One or more medicines, each with dosage and duration</td>
</tr>
<tr>
<td width="50%" align="center"><img src="images/doctor-vital-signs.png" alt="Vital signs" width="100%"><br><b>Vital signs</b><br>Every value is checked before saving</td>
<td width="50%" align="center"><img src="images/doctor-vitals-validation.png" alt="Validation message" width="80%"><br><b>Validation</b><br>Entering <code>NaN</code> as a temperature is rejected</td>
</tr>
</table>

**Full clinical record.** Notes, vital signs, calculated BMI, the graded assessment and the lab result appear together.

<img src="images/doctor-clinical-record.png" alt="Clinical record" width="100%">

<details>
<summary><b>Lab results</b></summary>

<img src="images/doctor-enter-lab-result.png" alt="Enter a lab result" width="70%">

<img src="images/doctor-lab-results.png" alt="Lab results list" width="100%">

</details>

**Main code:** [`ClinicalWindow.java`](src/gui/ClinicalWindow.java) (screens) and [`ClinicalManager.java`](src/service/ClinicalManager.java) (rules and saving)

## 🖥 Other screens

<table>
<tr>
<td width="50%" align="center"><img src="images/admin-hospital-assets.png" alt="Hospital assets" width="100%"><br><b>Admin:</b> wards, rooms and labs</td>
<td width="50%" align="center"><img src="images/admin-service-requests.png" alt="Service requests" width="100%"><br><b>Admin:</b> lab and imaging requests</td>
</tr>
<tr>
<td width="50%" align="center"><img src="images/manager-shift-roster.png" alt="Shift roster" width="100%"><br><b>Manager:</b> doctor shift roster</td>
<td width="50%" align="center"><img src="images/manager-revenue-report.png" alt="Revenue report" width="100%"><br><b>Manager:</b> revenue report</td>
</tr>
<tr>
<td width="50%" align="center"><img src="images/patient-book-slot.png" alt="Choose a slot" width="75%"><br><b>Patient:</b> choose a free 30-minute slot</td>
<td width="50%" align="center"><img src="images/admin-bill-confirm.png" alt="Bill confirmation" width="75%"><br><b>Admin:</b> bill with insurance discount</td>
</tr>
</table>

## 🧩 Design

The code is split into three packages, so the screens stay separate from the rules and the data.

| Package | Purpose | Files |
|---|---|---:|
| `gui` | Swing windows, forms and tables | 11 |
| `service` | Rules, validation and file storage | 7 |
| `model` | Users, appointments, bills and other records | 15 |

```mermaid
classDiagram
    class User {
        <<abstract>>
        -String userID
        -String username
        -String password
        +getRole()* String
        +getDashboardTitle()* String
        +isActive() boolean
    }
    User <|-- AdminStaff
    User <|-- MedicalManager
    User <|-- Doctor
    User <|-- Patient
```

| OOP concept | Where it is used |
|---|---|
| **Encapsulation** | Private fields, with setters that reject invalid values |
| **Inheritance** | Four user types extend `User` |
| **Abstraction** | `User` is abstract and leaves the role and dashboard title to each subclass |
| **Polymorphism** | The dashboard calls `getRole()` and `getDashboardTitle()` on any `User` |

## ▶ How to run

You need a Java Development Kit (JDK), version 8 or later. Nothing else has to be installed.

| System | Quick start |
|---|---|
| macOS | Open `run.command` |
| Windows | Open `run.bat` |

Or use a macOS or Linux terminal in the project folder:

```bash
javac -encoding UTF-8 -d out src/model/*.java src/service/*.java src/gui/*.java
java -cp out gui.Main
```

Start the program from the project folder, because it reads the `data` folder there.

**Demo accounts** (password for all: `demo123`)

| Role | Username |
|---|---|
| Admin staff | `admin_demo` |
| Medical manager | `manager_demo` |
| Doctor | `doctor_demo` |
| Patient | `patient_demo` |

> [!TIP]
> The sample shifts are in the past. To try a booking, sign in as the manager and add a future shift first.

## ⚠ Limitations

- Passwords are stored as plain text, so the system is for coursework only.
- Text files suit one running copy of the program, not several users at once.
- All names and medical details in `data` are sample data.

## 📁 Project structure

```
hospital-management-system/
├── src/
│   ├── gui/          # Swing screens (start: Main.java)
│   ├── service/      # rules, validation, file storage
│   └── model/        # users and hospital records
├── data/             # 24 sample text files
├── images/           # screenshots
├── run.command       # start on macOS
├── run.bat           # start on Windows
└── README.md
```

## 👥 Team

| Member | Contribution |
|---|---|
| **Younes Zibouche** (team leader) | User accounts, billing, rates, insurance and ward allocation |
| **Mohammad Irfaan Ally Bundhee** | Departments, specialties, assessment types, shifts and reports |
| **Abdullah Khaled Barabaa** | Consultations, vital signs, assessments, prescriptions, lab and imaging requests |
| **Ahmed Abdilahi Hassan** | Patient registration, appointments, patient records and feedback |

---

<p align="center">
  <sub>Developed for the <b>Object Oriented Development with Java</b> module (CT038-3-1-OODJ) · Asia Pacific University of Technology &amp; Innovation (APU)</sub>
</p>
