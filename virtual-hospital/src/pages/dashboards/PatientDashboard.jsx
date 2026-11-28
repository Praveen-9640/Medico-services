import React, { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import "./PatientDashboard.css";
import { apiFetch, clearSession } from "../../api/api";

// Fallback list - replaced by the doctors returned from doctor-service
const fallbackHospitalData = {
  Hyderabad: {
    "Apollo Hospital": [
      { name: "Dr. Ramesh", specialty: "Cardiologist", rating: 4.8, wait: "20 mins" },
      { name: "Dr. Anjali", specialty: "Dermatologist", rating: 4.5, wait: "15 mins" }
    ],
    "Yashoda Hospital": [
      { name: "Dr. Kiran", specialty: "Orthopedic", rating: 4.6, wait: "30 mins" }
    ]
  },
  Vijayawada: {
    "Manipal Hospital": [
      { name: "Dr. Suresh", specialty: "Neurologist", rating: 4.7, wait: "25 mins" }
    ]
  }
};

/** Groups the flat doctor list from the backend into { location: { hospital: [doctors] } } */
const groupDoctors = (list) => {
  const result = {};
  list.forEach((d) => {
    result[d.location] = result[d.location] || {};
    result[d.location][d.hospital] = result[d.location][d.hospital] || [];
    result[d.location][d.hospital].push({
      name: d.name,
      specialty: d.specialization,
      rating: d.rating,
      wait: d.waitTime,
    });
  });
  return result;
};

function PatientPage() {
  const navigate = useNavigate();
  const [hospitalData, setHospitalData] = useState(fallbackHospitalData);
  const [myAppointments, setMyAppointments] = useState([]);
  const [location, setLocation] = useState("");
  const [hospital, setHospital] = useState("");
  const [doctor, setDoctor] = useState(null);
  const [emergency, setEmergency] = useState(false);

  const [name, setName] = useState("");
  const [age, setAge] = useState("");
  const [gender, setGender] = useState("");
  const [bloodGroup, setBloodGroup] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [date, setDate] = useState("");
  const [time, setTime] = useState("");
  const [insurance, setInsurance] = useState("");
  const [symptoms, setSymptoms] = useState("");

  const loadMyAppointments = () => {
    apiFetch("/api/patients/my").then(setMyAppointments).catch(() => {});
  };

  useEffect(() => {
    apiFetch("/api/doctors")
      .then((list) => {
        if (list.length > 0) setHospitalData(groupDoctors(list));
      })
      .catch(() => {});
    loadMyAppointments();
  }, []);

  const logout = () => {
    clearSession();
    navigate("/roles");
  };

  const hospitals = location ? Object.keys(hospitalData[location]) : [];
  const doctors = hospital && location ? hospitalData[location][hospital] : [];

  const handleSubmit = async (e) => {
    e.preventDefault();

    const appointmentData = {
      name,
      age: Number(age),
      gender,
      bloodGroup,
      phone,
      email,
      location,
      hospital,
      doctor: doctor?.name,
      date,
      time,
      insurance,
      symptoms,
      emergency
    };

    console.log("📤 Sending:", appointmentData);

    try {
      // POST /api/patients through the gateway (JWT is attached automatically)
      const result = await apiFetch("/api/patients", {
        method: "POST",
        body: JSON.stringify(appointmentData)
      });
      console.log("✅ Saved:", result);

      alert("✅ Appointment booked successfully 🎉");
      loadMyAppointments();

      // OPTIONAL: Reset form
      setName("");
      setAge("");
      setGender("");
      setBloodGroup("");
      setPhone("");
      setEmail("");
      setLocation("");
      setHospital("");
      setDoctor(null);
      setDate("");
      setTime("");
      setInsurance("");
      setSymptoms("");
      setEmergency(false);

    } catch (error) {
      console.error("❌ ERROR:", error);
      alert("❌ " + error.message);
    }
  };

  return (
    <div className="patient-container">
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <h2>Book Appointment</h2>
        <button type="button" onClick={logout}>Logout</button>
      </div>

      <form onSubmit={handleSubmit} className={`patient-form ${emergency ? "emergency-mode" : ""}`}>
        <div className="form-grid">

          <input type="text" placeholder="Full Name"
            value={name} onChange={(e) => setName(e.target.value)} required />

          <input type="number" placeholder="Age"
            value={age} onChange={(e) => setAge(e.target.value)} required />

          <select value={gender} onChange={(e) => setGender(e.target.value)} required>
            <option value="">Gender</option>
            <option>Male</option>
            <option>Female</option>
            <option>Other</option>
          </select>

          <select value={bloodGroup} onChange={(e) => setBloodGroup(e.target.value)} required>
            <option value="">Blood Group</option>
            <option>A+</option>
            <option>B+</option>
            <option>O+</option>
            <option>AB+</option>
            <option>A-</option>
            <option>B-</option>
            <option>O-</option>
            <option>AB-</option>
          </select>

          <input type="tel" placeholder="Phone Number"
            value={phone} onChange={(e) => setPhone(e.target.value)} required />

          <input type="email" placeholder="Email Address"
            value={email} onChange={(e) => setEmail(e.target.value)} />

          <select value={location}
            onChange={(e) => {
              setLocation(e.target.value);
              setHospital("");
              setDoctor(null);
            }} required>
            <option value="">Select Location</option>
            {Object.keys(hospitalData).map((loc) => (
              <option key={loc}>{loc}</option>
            ))}
          </select>

          <select value={hospital}
            onChange={(e) => {
              setHospital(e.target.value);
              setDoctor(null);
            }} required disabled={!location}>
            <option value="">Select Hospital</option>
            {hospitals.map((hosp) => (
              <option key={hosp}>{hosp}</option>
            ))}
          </select>

          <select
            onChange={(e) =>
              setDoctor(doctors.find((doc) => doc.name === e.target.value))
            }
            required disabled={!hospital}>
            <option value="">Select Doctor</option>
            {doctors.map((doc) => (
              <option key={doc.name}>{doc.name}</option>
            ))}
          </select>

          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} required />
          <input type="time" value={time} onChange={(e) => setTime(e.target.value)} required />

          <select value={insurance} onChange={(e) => setInsurance(e.target.value)}>
            <option value="">Insurance Provider</option>
            <option>Star Health</option>
            <option>ICICI Lombard</option>
            <option>HDFC ERGO</option>
            <option>None</option>
          </select>

        </div>

        <textarea placeholder="Describe Symptoms..."
          value={symptoms}
          onChange={(e) => setSymptoms(e.target.value)}
          required />

        <div className="extra-section">
          <label>
            <input type="checkbox"
              checked={emergency}
              onChange={() => setEmergency(!emergency)} />
            Mark as Emergency 🚨
          </label>

          {doctor && (
            <div>
              <p><strong>Specialty:</strong> {doctor.specialty}</p>
              <p><strong>Rating:</strong> ⭐ {doctor.rating}</p>
              <p><strong>Wait:</strong> {doctor.wait}</p>
            </div>
          )}
        </div>

        <button type="submit">Confirm Appointment</button>
      </form>

      <h3 style={{ marginTop: 30 }}>My Appointments</h3>
      <table style={{ width: "100%", background: "white", borderCollapse: "collapse" }}>
        <thead>
          <tr style={{ textAlign: "left" }}>
            <th>Doctor</th><th>Hospital</th><th>Date</th><th>Time</th><th>Status</th>
          </tr>
        </thead>
        <tbody>
          {myAppointments.map((a) => (
            <tr key={a.id}>
              <td>{a.doctor}</td><td>{a.hospital}</td><td>{a.date}</td><td>{a.time}</td><td>{a.status}</td>
            </tr>
          ))}
          {myAppointments.length === 0 && (
            <tr><td colSpan="5">No appointments booked yet</td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}

export default PatientPage;