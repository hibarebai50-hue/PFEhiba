import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api';

export const adminService = {
  // Admin login
  login: (credentials) => axios.post(`${API_BASE_URL}/admin/login`, credentials),
  
  // Get all employees
  getAllEmployees: () => {
    const token = localStorage.getItem('token');
    return axios.get(`${API_BASE_URL}/admin/employees`, {
      headers: { Authorization: `Bearer ${token}` }
    });
  },
  
  // Search employees
  searchEmployees: (params) => {
    const token = localStorage.getItem('token');
    return axios.get(`${API_BASE_URL}/admin/employees/search`, { 
      params,
      headers: { Authorization: `Bearer ${token}` }
    });
  },
  
  // Create employee
  createEmployee: (data) => {
    const token = localStorage.getItem('token');
    return axios.post(`${API_BASE_URL}/admin/employees`, data, {
      headers: { Authorization: `Bearer ${token}` }
    });
  },
  
  // Update employee
  updateEmployee: (id, data) => {
    const token = localStorage.getItem('token');
    return axios.put(`${API_BASE_URL}/admin/employees/${id}`, data, {
      headers: { Authorization: `Bearer ${token}` }
    });
  },
  
  // Delete employee
  deleteEmployee: (id) => {
    const token = localStorage.getItem('token');
    return axios.delete(`${API_BASE_URL}/admin/employees/${id}`, {
      headers: { Authorization: `Bearer ${token}` }
    });
  },
};
