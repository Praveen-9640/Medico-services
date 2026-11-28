import "./DoctorDashboard.css";
import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { apiFetch, clearSession, getUser } from "../../api/api";

const STATUSES = ["Upcoming", "Live", "Completed", "Postponed", "Emergency", "Cancelled"];

function DoctorDashboard() {
  const navigate = useNavigate();
  const user = getUser();
  const [appointments, setAppointments] = useState([]);
  const [error, setError] = useState("");

  const load = useCallback(() => {
    apiFetch("/api/patients")
      .then(setAppointments)
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const countStatus = (status) =>
    appointments.filter((a) => a.status === status).length;

  const completedPct = appointments.length
    ? Math.round((countStatus("Completed") / appointments.length) * 100)
    : 0;

  const changeStatus = async (id, status) => {
    try {
      await apiFetch(`/api/patients/${id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status }),
      });
      load();
    } catch (err) {
      alert(err.message);
    }
  };

  const logout = () => {
    clearSession();
    navigate("/roles");
  };

  return (
    <div className="doctor-layout">
      {/* SIDEBAR */}
      <div className="doctor-sidebar">
        <h2>Doctor Panel</h2>
        <ul>
          <li className="active">Dashboard</li>
          <li>My Appointments</li>
          <li>Patients</li>
          <li>Prescriptions</li>
          <li>Profile</li>
        </ul>
      </div>

      {/* MAIN CONTENT */}
      <div className="doctor-main">
        <div className="doctor-topbar">
          <h2>Welcome {user?.name} 👨‍⚕️</h2>
          <button className="logout-btn" onClick={logout}>Logout</button>
        </div>

        {error && <p style={{ color: "#dc2626" }}>{error}</p>}

        {/* STATUS CARDS */}
        <div className="doctor-cards">
          <div className="doc-card live"><h4>Live</h4><h2>{countStatus("Live")}</h2></div>
          <div className="doc-card postponed"><h4>Postponed</h4><h2>{countStatus("Postponed")}</h2></div>
          <div className="doc-card completed"><h4>Completed</h4><h2>{countStatus("Completed")}</h2></div>
          <div className="doc-card emergency"><h4>Emergency</h4><h2>{countStatus("Emergency")}</h2></div>
        </div>

        {/* WORKLOAD PROGRESS */}
        <div className="workload-section">
          <h3>Workload</h3>
          <div className="progress-bar">
            <div className="progress-fill" style={{ width: `${completedPct}%` }}></div>
          </div>
          <p>{completedPct}% of appointments completed</p>
        </div>

        {/* SCHEDULE */}
        <div className="schedule-section">
          <h3>Appointments</h3>
          <table>
            <thead>
              <tr>
                <th>Patient</th>
                <th>Doctor</th>
                <th>Date</th>
                <th>Time</th>
                <th>Status</th>
                <th>Change</th>
              </tr>
            </thead>
            <tbody>
              {appointments.map((appt) => (
                <tr key={appt.id}>
                  <td>{appt.name}</td>
                  <td>{appt.doctor}</td>
                  <td>{appt.date}</td>
                  <td>{appt.time}</td>
                  <td>
                    <span className={`status-badge ${appt.status.toLowerCase()}`}>{appt.status}</span>
                  </td>
                  <td>
                    <select value={appt.status} onChange={(e) => changeStatus(appt.id, e.target.value)}>
                      {STATUSES.map((s) => <option key={s}>{s}</option>)}
                    </select>
                  </td>
                </tr>
              ))}
              {appointments.length === 0 && (
                <tr><td colSpan="6">No appointments yet</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

export default DoctorDashboard;
