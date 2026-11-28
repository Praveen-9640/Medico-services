import { useNavigate } from "react-router-dom";
import "./Home.css";
import doctorImage from "../assets/doctor.jpg";

function Home() {
  const navigate = useNavigate();

  return (
    <div className="hero-container">
      <div className="hero-left">
        <h1>
          Your Health, <span>Virtually Connected</span>
        </h1>

        <p>
          Experience the future of healthcare with our comprehensive online
          medical system. Book virtual consultations, access your medical
          records, and manage prescriptions all in one secure platform.
        </p>

        <div className="hero-buttons">
          <button
            className="primary-btn"
            onClick={() => navigate("/roles")}
          >
            Get Started Today
          </button>

          <button className="secondary-btn">
            Learn More
          </button>
        </div>

        <div className="hero-stats">
          <div className="stat">
            <span className="dot green"></span>
            HIPAA Compliant
          </div>
          <div className="stat">
            <span className="dot blue"></span>
            24/7 Available
          </div>
          <div className="stat">
            <span className="dot purple"></span>
            2,500+ Users
          </div>
        </div>
      </div>

      <div className="hero-right">
        <img src={doctorImage} alt="doctor" />
      </div>
    </div>
  );
}

export default Home;