import "./PharmacistDashboard.css";
import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { apiFetch, clearSession } from "../../api/api";

const LOW_STOCK = 10;

function PharmacistDashboard() {
  const navigate = useNavigate();
  const [medicines, setMedicines] = useState([]);
  const [error, setError] = useState("");

  const load = useCallback(() => {
    apiFetch("/api/medicines")
      .then(setMedicines)
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const lowStock = medicines.filter((m) => m.quantity <= LOW_STOCK);

  const act = async (id, action, quantity) => {
    try {
      await apiFetch(`/api/medicines/${id}/${action}`, {
        method: "POST",
        body: JSON.stringify({ quantity }),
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
    <div className="pharma-container">
      <header className="pharma-header">
        <h1>Pharmacist Dashboard</h1>
        <button className="logout-btn" onClick={logout}>Logout</button>
      </header>

      {error && <p style={{ color: "#dc2626" }}>{error}</p>}

      <div className="pharma-cards">
        <div className="card">
          <h3>Medicine Inventory</h3>
          <p>{medicines.length} Medicines Available</p>
        </div>
        <div className="card">
          <h3>Low Stock Alerts</h3>
          <p>{lowStock.length} Medicines Running Low</p>
        </div>
      </div>

      <h2 style={{ marginTop: 40, color: "#1e3a8a" }}>Inventory</h2>
      <table style={{ width: "100%", background: "white", borderRadius: 12, borderCollapse: "collapse" }}>
        <thead>
          <tr style={{ textAlign: "left" }}>
            <th style={{ padding: 12 }}>Medicine</th>
            <th>Quantity</th>
            <th>Price (₹)</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {medicines.map((m) => (
            <tr key={m.id} style={{ borderTop: "1px solid #e5e7eb" }}>
              <td style={{ padding: 12 }}>{m.name}</td>
              <td style={{ color: m.quantity <= LOW_STOCK ? "#dc2626" : "inherit", fontWeight: 600 }}>
                {m.quantity}
              </td>
              <td>{m.price}</td>
              <td>
                <button onClick={() => act(m.id, "dispense", 1)}>Dispense 1</button>{" "}
                <button onClick={() => act(m.id, "restock", 10)}>Restock +10</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default PharmacistDashboard;
