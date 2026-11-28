import "./AdminDashboard.css";
import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { apiFetch, clearSession } from "../../api/api";
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell
} from "recharts";

function AdminDashboard() {
  const [activePage, setActivePage] = useState("dashboard");
  const [users, setUsers] = useState([]);
  const navigate = useNavigate();

  // Users come from auth-service through the API gateway (ADMIN token required)
  const loadUsers = () => {
    apiFetch("/api/admin/users")
      .then(setUsers)
      .catch((err) => alert(err.message));
  };

  useEffect(() => {
    loadUsers();
  }, []);

  // 📊 DYNAMIC COUNTS
  const totalUsers = users.length;
  const totalDoctors = users.filter(u => u.role === "DOCTOR").length;
  const totalPatients = users.filter(u => u.role === "PATIENT").length;

  const barData = [
    { year: "2021", users: 98 },
    { year: "2022", users: 101 },
    { year: "2023", users: 111 },
    { year: "2024", users: totalUsers }
  ];

  const pieData = [
    { name: "Doctors", value: totalDoctors },
    { name: "Patients", value: totalPatients },
    { name: "Others", value: totalUsers - totalDoctors - totalPatients }
  ];

  const COLORS = ["#7c3aed", "#22c55e", "#f97316"];

  // Delete a user in the database (DELETE /api/admin/users/{id})
  const handleDelete = async (id) => {
    if (!window.confirm("Delete this user?")) return;
    try {
      await apiFetch(`/api/admin/users/${id}`, { method: "DELETE" });
      setUsers(users.filter((user) => user.id !== id));
    } catch (err) {
      alert(err.message);
    }
  };

  const logout = () => {
    clearSession();
    navigate("/roles");
  };

  // ================= DASHBOARD =================
  const renderDashboard = () => (
    <>
      <div className="card-grid">
        <div className="card"><h4>Total Users</h4><h2>{totalUsers}</h2></div>
        <div className="card"><h4>Total Doctors</h4><h2>{totalDoctors}</h2></div>
        <div className="card"><h4>Total Patients</h4><h2>{totalPatients}</h2></div>
        <div className="card"><h4>Revenue</h4><h2>₹ 2,40,000</h2></div>
      </div>

      <div className="chart-section">
        <h3>User Growth</h3>
        <ResponsiveContainer width="100%" height={300}>
          <BarChart data={barData}>
            <XAxis dataKey="year" />
            <YAxis />
            <Tooltip />
            <Bar dataKey="users" fill="#7c3aed" />
          </BarChart>
        </ResponsiveContainer>
      </div>

      <div className="chart-section">
        <h3>User Distribution</h3>
        <ResponsiveContainer width="100%" height={300}>
          <PieChart>
            <Pie data={pieData} innerRadius={70} outerRadius={110} dataKey="value">
              {pieData.map((entry, index) => (
                <Cell key={index} fill={COLORS[index]} />
              ))}
            </Pie>
            <Tooltip />
          </PieChart>
        </ResponsiveContainer>
      </div>
    </>
  );

  // ================= USERS =================
  const renderUsers = () => (
    <div className="section">
      <h3>Manage Users</h3>

      <table className="user-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Name</th>
            <th>Email</th>
            <th>Role</th>
            <th>Action</th>
          </tr>
        </thead>

        <tbody>
          {users.map(user => (
            <tr key={user.id}>
              <td>{user.id}</td>
              <td>{user.name}</td>
              <td>{user.email}</td>
              <td>
                <span className={`role ${user.role.toLowerCase()}`}>
                  {user.role}
                </span>
              </td>
              <td>
                <button onClick={() => handleDelete(user.id)} className="delete-btn">
                  Delete
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );

  // ================= OTHER PAGES =================
  const renderAppointments = () => (
    <div className="section"><h3>Appointments</h3></div>
  );

  const renderReports = () => (
    <div className="section"><h3>Reports</h3></div>
  );

  const renderSettings = () => (
    <div className="section"><h3>Settings</h3></div>
  );

  return (
    <div className="admin-layout">
      <div className="sidebar">
        <h2>VHMS Admin</h2>
        <ul>
          <li onClick={() => setActivePage("dashboard")}>Dashboard</li>
          <li onClick={() => setActivePage("users")}>Users</li>
          <li onClick={() => navigate("/doctor")}>Doctors</li>
          <li onClick={() => setActivePage("appointments")}>Appointments</li>
          <li onClick={() => setActivePage("reports")}>Reports</li>
          <li onClick={() => setActivePage("settings")}>Settings</li>
          <li onClick={logout}>Logout</li>
        </ul>
      </div>

      <div className="admin-content">
        {activePage === "dashboard" && renderDashboard()}
        {activePage === "users" && renderUsers()}
        {activePage === "appointments" && renderAppointments()}
        {activePage === "reports" && renderReports()}
        {activePage === "settings" && renderSettings()}
      </div>
    </div>
  );
}

export default AdminDashboard;