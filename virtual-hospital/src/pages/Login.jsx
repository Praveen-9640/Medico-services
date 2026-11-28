import "./Login.css";
import { useNavigate, useLocation, Link } from "react-router-dom";
import { useState, useEffect } from "react";
import loginImage from "../assets/login.png";
import { apiFetch, saveSession } from "../api/api";

function Login() {
  const navigate = useNavigate();
  const location = useLocation();

  // Role chosen on the previous page (Admin / Doctor / Patient / Pharmacist)
  const roleFromPrev = location.state?.role || "admin";

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [remember, setRemember] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [toast, setToast] = useState("");

  // Automatically dismiss the popup after 4 seconds
  useEffect(() => {
    if (toast) {
      const timer = setTimeout(() => {
        setToast("");
      }, 4000);
      return () => clearTimeout(timer);
    }
  }, [toast]);

  // Auto-fill the e-mail that was remembered last time
  useEffect(() => {
    const saved = localStorage.getItem("vhms_remembered_email");
    if (saved) {
      setEmail(saved);
      setRemember(true);
    }
  }, []);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");

    if (!email || !password) {
      setError("Please enter email and password");
      return;
    }

    setLoading(true);
    const normalizedEmail = email.trim().toLowerCase();
    try {
      // Real authentication: backend checks the BCrypt hash and returns a signed JWT
      const data = await apiFetch("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password, role: roleFromPrev }),
      });

      // Clear failed attempts counter on successful login
      sessionStorage.removeItem(`vhms_failed_${normalizedEmail}`);

      saveSession(data.token, data.user);

      if (remember) localStorage.setItem("vhms_remembered_email", email);
      else localStorage.removeItem("vhms_remembered_email");

      navigate(`/${data.user.role.toLowerCase()}`);
    } catch (err) {
      const prevCount = parseInt(sessionStorage.getItem(`vhms_failed_${normalizedEmail}`) || "0", 10);
      const currentCount = prevCount + 1;
      sessionStorage.setItem(`vhms_failed_${normalizedEmail}`, currentCount.toString());

      const isThirdFailedAttempt =
        currentCount >= 3 ||
        (err.message && (
          err.message.includes("3 consecutive incorrect password attempts") ||
          err.message.includes("removed") ||
          err.message.includes("blocked")
        ));

      if (isThirdFailedAttempt) {
        sessionStorage.removeItem(`vhms_failed_${normalizedEmail}`);
        const notificationMsg = "Your email account has been removed due to 3 consecutive incorrect password attempts.";
        setToast(notificationMsg);
        setError(notificationMsg);
      } else {
        setError(err.message);
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-container">
      {toast && (
        <div className="toast-notification">
          <span>{toast}</span>
        </div>
      )}
      <div className="login-card">
        {/* LEFT SIDE */}
        <form className="login-left" onSubmit={handleLogin}>
          <h1>{roleFromPrev.toUpperCase()} Login</h1>
          <p>Please login to continue</p>

          <input
            type="email"
            placeholder="Enter E-mail"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />

          <input
            type="password"
            placeholder="Enter Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />

          {error && (
            <p style={{ color: "#dc2626", whiteSpace: "pre-line", margin: "6px 0" }}>{error}</p>
          )}

          <div className="remember-me">
            <label>Remember Me</label>
            <input
              type="checkbox"
              checked={remember}
              onChange={() => setRemember(!remember)}
            />
          </div>

          <button className="login-btn" type="submit" disabled={loading}>
            {loading ? "SIGNING IN..." : "SIGN IN"}
          </button>

          {roleFromPrev !== "admin" && (
            <p style={{ marginTop: 14 }}>
              New here? <Link to="/signup" state={{ role: roleFromPrev }}>Create an account</Link>
            </p>
          )}
        </form>

        {/* RIGHT SIDE */}
        <div className="login-right">
          <img src={loginImage} alt="Login Illustration" />
        </div>
      </div>
    </div>
  );
}

export default Login;
