import { useNavigate } from "react-router-dom";
import "./RoleSelection.css";
import adminIcon from "../assets/admin.png";
import doctorIcon from "../assets/doctor.png";
import patientIcon from "../assets/patient.png";
import pharmaIcon from "../assets/pharma.png";

function RoleSelection() {
  const navigate = useNavigate();

  const roles = [
    { name: "Admin", icon: adminIcon, path: "admin" },
    { name: "Doctor", icon: doctorIcon, path: "doctor" },
    { name: "Patient", icon: patientIcon, path: "patient" },
    { name: "Pharmacist", icon: pharmaIcon, path: "pharmacist" },
  ];

  return (
    <div className="role-container">
      <h2>Select Your Role</h2>

      <div className="role-grid">
        {roles.map((role, index) => (
          <div
            key={index}
            className="role-card"
            onClick={() =>
              navigate("/login", { state: { role: role.path } })
            }
          >
            <img src={role.icon} alt={role.name} />
            <h3>{role.name}</h3>
            <p>Continue as {role.name}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export default RoleSelection;