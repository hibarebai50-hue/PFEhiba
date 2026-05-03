import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { adminService } from '../services/adminService';
import './AdminDashboard.css';

const AdminDashboard = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('search');
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchEmail, setSearchEmail] = useState('');
  
  // Form state
  const [formData, setFormData] = useState({
    nom: '', prenom: '', email: '', password: '',
    role: 'ROLE_EMPLOYEE', dateNaissance: '', adresse: '',
    telMobile: '', telFixe: ''
  });
  const [editingId, setEditingId] = useState(null);

  useEffect(() => {
    loadEmployees();
  }, []);

  const loadEmployees = async () => {
    try {
      const response = await adminService.getAllEmployees();
      setEmployees(response.data);
    } catch (error) {
      console.error('Error loading employees:', error);
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = async () => {
    try {
      const response = await adminService.searchEmployees({ email: searchEmail });
      setEmployees(response.data);
    } catch (error) {
      alert('Search failed');
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();

    // Validate email domain on creation only
    if (!editingId && !formData.email.endsWith('@banquezitouna.com')) {
      alert('Email must contain @banquezitouna.com');
      return;
    }

    try {
      if (editingId) {
        await adminService.updateEmployee(editingId, formData);
        alert('Employee updated successfully');
      } else {
        await adminService.createEmployee(formData);
        alert('Employee created successfully');
      }
      resetForm();
      loadEmployees();
    } catch (error) {
      alert(error.response?.data?.message || 'Operation failed');
    }
  };

  const handleEdit = (employee) => {
    setFormData({
      nom: employee.nom, prenom: employee.prenom, email: employee.email,
      password: '', role: employee.role, dateNaissance: employee.dateNaissance || '',
      adresse: employee.adresse || '', telMobile: employee.telMobile || '',
      telFixe: employee.telFixe || ''
    });
    setEditingId(employee.id);
    setActiveTab('add');
  };

  const handleDelete = async (id) => {
    if (window.confirm('Are you sure you want to delete this employee?')) {
      try {
        await adminService.deleteEmployee(id);
        // Remove from local state immediately after confirmed deletion
        setEmployees(prev => prev.filter(emp => emp.id !== id));
        alert('Employee deleted successfully');
      } catch (error) {
        alert(error.response?.data?.message || 'Delete failed');
      }
    }
  };

  const resetForm = () => {
    setFormData({
      nom: '', prenom: '', email: '', password: '',
      role: 'ROLE_EMPLOYEE', dateNaissance: '', adresse: '',
      telMobile: '', telFixe: ''
    });
    setEditingId(null);
  };

  const handleLogout = () => {
    localStorage.clear();
    navigate('/');
  };

  if (loading) return <div className="admin-loading">Loading...</div>;

  return (
    <div className="admin-dashboard">
      <header className="admin-header">
        <h1>Administration Dashboard</h1>
        <button onClick={handleLogout} className="admin-logout-btn">Logout</button>
      </header>

      <div className="admin-tabs">
        <button className={activeTab === 'search' ? 'active' : ''} onClick={() => setActiveTab('search')}>
          Search Employee
        </button>
        <button className={activeTab === 'add' ? 'active' : ''} onClick={() => { setActiveTab('add'); resetForm(); }}>
          {editingId ? 'Edit Employee' : 'Add Employee'}
        </button>
      </div>

      <div className="admin-content">
        {activeTab === 'search' && (
          <div className="admin-search-section">
            <div className="admin-search-bar">
              <input
                type="text"
                placeholder="Search by email..."
                value={searchEmail}
                onChange={(e) => setSearchEmail(e.target.value)}
              />
              <button onClick={handleSearch}>Search</button>
              <button onClick={loadEmployees}>Show All</button>
            </div>

            <table className="admin-table">
              <thead>
                <tr>
                  <th>ID</th><th>Nom</th><th>Prenom</th><th>Email</th>
                  <th>Role</th><th>Created At</th><th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {employees.map(emp => (
                  <tr key={emp.id}>
                    <td>{emp.id}</td>
                    <td>{emp.nom}</td>
                    <td>{emp.prenom}</td>
                    <td>{emp.email}</td>
                    <td>{emp.role}</td>
                    <td>{new Date(emp.createdAt).toLocaleDateString()}</td>
                    <td>
                      <button onClick={() => handleEdit(emp)} className="btn-edit">Edit</button>
                      <button onClick={() => handleDelete(emp.id)} className="btn-delete">Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {activeTab === 'add' && (
          <form onSubmit={handleCreate} className="admin-form">
            <h2>{editingId ? 'Edit Employee' : 'Create New Employee'}</h2>
            <div className="form-grid">
              {/* nom / prenom / dateNaissance : read-only when editing */}
              <input
                placeholder="Nom *"
                value={formData.nom}
                onChange={e => setFormData({...formData, nom: e.target.value})}
                required={!editingId}
                disabled={!!editingId}
              />
              <input
                placeholder="Prenom *"
                value={formData.prenom}
                onChange={e => setFormData({...formData, prenom: e.target.value})}
                required={!editingId}
                disabled={!!editingId}
              />
              <input
                placeholder="Email *@banquezitouna.com"
                value={formData.email}
                onChange={e => setFormData({...formData, email: e.target.value})}
                required={!editingId}
                disabled={!!editingId}
              />
              {!editingId && (
                <input
                  type="password"
                  placeholder="Password * (min 8 chars, 1 digit)"
                  value={formData.password}
                  onChange={e => setFormData({...formData, password: e.target.value})}
                  required
                />
              )}
              <input
                type="date"
                placeholder="Date de Naissance"
                value={formData.dateNaissance}
                onChange={e => setFormData({...formData, dateNaissance: e.target.value})}
                disabled={!!editingId}
              />
              {/* Editable fields */}
              <input
                placeholder="Adresse"
                value={formData.adresse}
                onChange={e => setFormData({...formData, adresse: e.target.value})}
              />
              <input
                placeholder="Tel Mobile (+216XXXXXXXX)"
                value={formData.telMobile}
                onChange={e => setFormData({...formData, telMobile: e.target.value})}
              />
              <input
                placeholder="Tel Fixe (8 digits)"
                value={formData.telFixe}
                onChange={e => setFormData({...formData, telFixe: e.target.value})}
              />
              <select value={formData.role} onChange={e => setFormData({...formData, role: e.target.value})}>
                <option value="ROLE_EMPLOYEE">ROLE_EMPLOYEE</option>
                <option value="ROLE_ADMIN">ROLE_ADMIN</option>
              </select>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn-submit">{editingId ? 'Update' : 'Create'}</button>
              {editingId && <button type="button" onClick={resetForm} className="btn-cancel">Cancel</button>}
            </div>
          </form>
        )}
      </div>
    </div>
  );
};

export default AdminDashboard;
