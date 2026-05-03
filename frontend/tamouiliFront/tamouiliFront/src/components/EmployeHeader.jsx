import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import employeService from '../services/employeService';
import logoZitouna from '../assets/images/logo-zitouna.png';
import './EmployeHeader.css';

const EmployeHeader = () => {
  const { user } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [showNotifications, setShowNotifications] = useState(false);

  useEffect(() => {
    console.log('👤 EmployeHeader - User from context:', user);
    
    if (user) {
      fetchNotifications();
      fetchUnreadCount();
    }
  }, [user]);

  const fetchNotifications = async () => {
    try {
      const notifs = await employeService.getMyNotifications();
      setNotifications(notifs.slice(0, 5));
    } catch (error) {
      console.error('❌ Error fetching notifications:', error);
    }
  };

  const fetchUnreadCount = async () => {
    try {
      const count = await employeService.getUnreadCount();
      setUnreadCount(count || 0);
    } catch (error) {
      console.error('❌ Error fetching unread count:', error);
    }
  };

  const handleMarkAsRead = async (notificationId) => {
    try {
      await employeService.markAsRead(notificationId);
      setUnreadCount(prev => Math.max(0, prev - 1));
      setNotifications(prev =>
        prev.map(n => n.idNotification === notificationId ? { ...n, lu: true } : n)
      );
    } catch (error) {
      console.error('Error marking as read:', error);
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await employeService.markAllAsRead();
      setUnreadCount(0);
      setNotifications(prev => prev.map(n => ({ ...n, lu: true })));
    } catch (error) {
      console.error('Error marking all as read:', error);
    }
  };

  return (
    <header className="employe-header">
      <div className="header-container">
        <div className="header-left">
          <img src={logoZitouna} alt="Banque Zitouna" className="header-logo" />
          <span className="header-title">Tamouili - Espace Employé</span>
        </div>

        <div className="header-right">
          <div className="notification-container">
            <button
              className="notification-btn"
              onClick={() => setShowNotifications(!showNotifications)}
              title="Notifications"
            >
              <svg 
                className="notification-icon" 
                width="24" 
                height="24" 
                viewBox="0 0 24 24" 
                fill="none" 
                xmlns="http://www.w3.org/2000/svg"
              >
                <path 
                  d="M12 22C13.1 22 14 21.1 14 20H10C10 21.1 10.9 22 12 22ZM18 16V11C18 7.93 16.37 5.36 13.5 4.68V4C13.5 3.17 12.83 2.5 12 2.5C11.17 2.5 10.5 3.17 10.5 4V4.68C7.64 5.36 6 7.92 6 11V16L4 18V19H20V18L18 16Z" 
                  fill="currentColor"
                />
              </svg>
              {unreadCount > 0 && <span className="notification-badge">{unreadCount > 99 ? '99+' : unreadCount}</span>}
            </button>

            {showNotifications && (
              <div className="notification-dropdown">
                <div className="notification-header">
                  <h4>Notifications</h4>
                  {unreadCount > 0 && (
                    <button className="mark-all-read" onClick={handleMarkAllAsRead}>
                      Tout marquer comme lu
                    </button>
                  )}
                </div>
                <div className="notification-list">
                  {notifications.length === 0 ? (
                    <p className="no-notifications">Aucune notification</p>
                  ) : (
                    notifications.map(notif => (
                      <div
                        key={notif.idNotification}
                        className={`notification-item ${!notif.lu ? 'unread' : ''}`}
                        onClick={() => !notif.lu && handleMarkAsRead(notif.idNotification)}
                      >
                        <p className="notification-message">{notif.message}</p>
                        <span className="notification-time">
                          {new Date(notif.dateEnvoi).toLocaleDateString('fr-FR')}
                        </span>
                      </div>
                    ))
                  )}
                </div>
              </div>
            )}
          </div>

          <div className="user-info">
            <span className="user-name">
              {user?.prenom && user?.nom 
                ? `${user.prenom} ${user.nom}` 
                : user?.email || 'Utilisateur'}
            </span>
            <span className="user-role">{user?.role || 'Employé'}</span>
          </div>
        </div>
      </div>
    </header>
  );
};

export default EmployeHeader;
