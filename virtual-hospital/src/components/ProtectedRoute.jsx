import { Navigate } from "react-router-dom";
import { getToken, getUser } from "../api/api";

/**
 * Blocks a page unless the user is logged in (JWT present) and has one of
 * the allowed roles. The backend enforces the same rules - this only keeps
 * the UI honest.
 */
function ProtectedRoute({ allowedRoles, children }) {
  const token = getToken();
  const user = getUser();

  if (!token || !user) {
    return <Navigate to="/roles" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role.toLowerCase())) {
    return <Navigate to="/roles" replace />;
  }

  return children;
}

export default ProtectedRoute;
