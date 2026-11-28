import "./Login.css";
import "./Signup.css";
import { useState } from "react";
import { useNavigate, useLocation, Link } from "react-router-dom";
import loginImage from "../assets/login.png";
import { apiFetch } from "../api/api";

function Signup() {
  const navigate = useNavigate();
  const location = useLocation();

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState(location.state?.role?.toUpperCase() || "PATIENT");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSignup = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await apiFetch("/api/auth/signup", {
        method: "POST",
        body: JSON.stringify({ name, email, password, role }),
      });
      alert("Account created. Please login.");
      navigate("/login", { state: { role: role.toLowerCase() } });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-container">
      <div className="login-card">
        <form className="login-left" onSubmit={handleSignup}>
          <h1>Create Account</h1>
          <p>Register to use the Virtual Hospital</p>

          <input type="text" placeholder="Full Name" value={name}
            onChange={(e) => setName(e.target.value)} required />
          <input type="email" placeholder="E-mail" value={email}
            onChange={(e) => setEmail(e.target.value)} required />
          <input type="password" placeholder="Password (min 6 characters)" value={password}
            onChange={(e) => setPassword(e.target.value)} required />

          <select value={role} onChange={(e) => setRole(e.target.value)}
            style={{ padding: 12, borderRadius: 8, border: "1px solid #ccc", marginBottom: 10 }}>
            <option value="PATIENT">Patient</option>
            <option value="DOCTOR">Doctor</option>
            <option value="PHARMACIST">Pharmacist</option>
          </select>

          {error && (
            <p style={{ color: "#dc2626", whiteSpace: "pre-line", margin: "6px 0" }}>{error}</p>
          )}

          <button className="login-btn" type="submit" disabled={loading}>
            {loading ? "CREATING..." : "SIGN UP"}
          </button>

          <p style={{ marginTop: 14 }}>
            Already registered? <Link to="/roles">Login</Link>
          </p>
        </form>

        <div className="login-right">
          <img src={loginImage} alt="Signup Illustration" />
        </div>
      </div>
    </div>
  );
}

export default Signup;
