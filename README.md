# TimeTrix – Intelligent Academic Timetable Management and Generation System

TimeTrix is a web-based academic timetable management and generation system designed to simplify the process of creating, managing, and maintaining college timetables.

It helps academic administrators manage faculty, classrooms, subjects, teaching assignments, time slots, and academic classes while generating timetables with constraint-based scheduling.

## 🚀 Features

- **Dashboard:** View important academic scheduling information.
- **Faculty Management:** Manage faculty records and availability.
- **Class & Program Management:** Organize academic programs and classes.
- **Subject Management:** Manage subjects and their academic details.
- **Classroom Management:** Maintain classroom information and room policies.
- **Teaching Assignments:** Manage faculty-subject-class assignments.
- **Time Slot Management:** Configure academic time slots.
- **Timetable Generation:** Generate timetables using constraint-based scheduling.
- **Conflict Detection:** Identify scheduling conflicts.
- **Timetable Editing:** Make changes to generated timetable entries.
- **Excel Export:** Export timetable reports for further use.

## 🛠️ Technology Stack

### Frontend
- React.js
- Vite
- Tailwind CSS
- Axios
- React Router

### Backend
- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- Maven
- Apache POI

### Database
- MySQL

## 🏗️ System Architecture

```text
        React Frontend
              |
              | Axios API Requests
              |
        Spring Boot Backend
              |
       REST API Controllers
              |
         Service Layer
              |
        Repository Layer
              |
          Hibernate
              |
          MySQL DB
```

## 🧠 Timetable Generation

TimeTrix uses constraint-based scheduling to generate academic timetables.

The scheduling approach includes:

- Constraint Satisfaction Problem (CSP)
- Backtracking
- Minimum Remaining Values (MRV)
- Forward Checking
- Conflict Detection

### Scheduling Constraints

- Avoid faculty scheduling conflicts.
- Avoid classroom allocation conflicts.
- Avoid class or batch timetable overlaps.
- Consider faculty availability and subject eligibility.
- Consider classroom capacity and room type.
- Schedule practical sessions in consecutive periods.
- Prevent practical sessions from crossing breaks.

## 📂 Project Structure

```text
TimeTrix/
│
├── backend/
│   └── timetable-backend/
│       ├── src/
│       │   ├── main/
│       │   │   ├── java/
│       │   │   └── resources/
│       │   └── test/
│       ├── sql/
│       ├── scripts/
│       ├── pom.xml
│       ├── mvnw
│       └── mvnw.cmd
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── components/
│   │   ├── hooks/
│   │   ├── layouts/
│   │   ├── pages/
│   │   ├── services/
│   │   └── utils/
│   ├── package.json
│   └── vite.config.js
│
├── sql/
├── timetable.sql
└── .gitignore
```

## ⚙️ Getting Started

### Prerequisites

Make sure you have installed:

- Java 21 or compatible version
- Node.js and npm
- MySQL
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/Harsh15654/TimeTrix.git
cd TimeTrix
```

### 2. Database Configuration

Create a MySQL database named:

```sql
CREATE DATABASE college_timetable;
```

Review the SQL scripts included in the repository and execute the required database setup scripts.

### 3. Configure Backend

Navigate to:

```bash
cd backend/timetable-backend
```

Open:

`src/main/resources/application.properties`

Configure your local MySQL connection details, including database username and password.

### 4. Run Backend

On Windows:

```bash
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

The backend is configured to run on port `8080`.

### 5. Run Frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

The frontend development server runs on Vite's default port `5173`.

Open the local URL displayed in your terminal.

## 🔒 Security Note

- Do not commit database passwords, API keys, or other sensitive credentials.
- Configure your own local database credentials before running the backend.
- Keep environment-specific configuration out of public repositories.

## 🔮 Future Enhancements

- Role-based access for Admin, Faculty, and Students.
- Secure authentication and authorization.
- Multi-college support.
- Student and faculty personalized timetable views.
- Notifications and academic calendar integration.
- Mobile application (Android).
- Advanced timetable analytics.

## 👨‍💻 Author

**Harsh Singh**

GitHub: [@Harsh15654](https://github.com/Harsh15654)

Project: [TimeTrix](https://github.com/Harsh15654/TimeTrix)

---

*TimeTrix – Making Academic Timetable Management Smarter and Simpler.*
