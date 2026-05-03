import React, { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import notificationService from '../services/notificationService';
import logoZitouna from '../assets/images/logo-zitouna.png';
import './Header.css';

const Header = ({ onMenuClick, isRTL, toggleLanguage }) => {
  const navigate = useNavigate();
  const { t } = useTranslation();
  const { user, isAuthenticated, logout } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [showNotifications, setShowNotifications] = useState(false);
  const notificationRef = useRef(null);

  useEffect(() => {
    if (isAuthenticated && user) {
      fetchUnreadCount();
      fetchNotifications();
    }
  }, [isAuthenticated, user]);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (notificationRef.current && !notificationRef.current.contains(event.target)) {
        setShowNotifications(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const fetchUnreadCount = async () => {
    try {
      const count = await notificationService.getUnreadCount();
      setUnreadCount(count);
    } catch (error) {
      console.error('Error fetching unread count:', error);
    }
  };

  const fetchNotifications = async () => {
    try {
      const notifs = await notificationService.getMyNotifications();
      setNotifications(notifs.slice(0, 5)); // Show only last 5
    } catch (error) {
      console.error('Error fetching notifications:', error);
    }
  };

  const handleNotificationClick = async (notification) => {
    if (!notification.lu) {
      await notificationService.markAsRead(notification.idNotification);
      setUnreadCount(prev => Math.max(0, prev - 1));
      setNotifications(prev => 
        prev.map(n => n.idNotification === notification.idNotification ? { ...n, lu: true } : n)
      );
    }
  };

  const handleLogin = () => {
    navigate('/login');
  };

  const handleLogout = () => {
    console.log('🔴 Header: Logout button clicked');
    logout();
  };

  return (
    <header className="header">
      <div className="header-container">
        {/* Menu Toggle Button - Visible on mobile/tablet */}
        {onMenuClick && (
          <button className="menu-toggle" onClick={onMenuClick} title="Menu">
            ☰
          </button>
        )}
        
        {/* Left Section - Logo */}
        <div className="header-left">
          <img 
            src={logoZitouna} 
            alt="Banque Zitouna" 
            className="header-logo"
          />
          <span className="header-title">{t('header.title')}</span>
        </div>

        {/* Right Section - Controls */}
        <div className="header-right">
          {/* Language Switcher */}
          <button 
            className="language-switch"
            onClick={toggleLanguage}
          >
            {isRTL ? 'FR' : 'العربية'}
          </button>

          {/* User Info & Auth Buttons */}
          {isAuthenticated && user ? (
            <div className="user-info-header">
              {/* Notification Icon with Dropdown */}
              <div className="notification-container" ref={notificationRef}>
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
                        <button 
                          className="mark-all-read"
                          onClick={async () => {
                            await notificationService.markAllAsRead();
                            setUnreadCount(0);
                            setNotifications(prev => prev.map(n => ({ ...n, lu: true })));
                          }}
                        >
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
                            onClick={() => handleNotificationClick(notif)}
                          >
                            <p className="notification-message">{notif.message}</p>
                            <span className="notification-time">
                              {notificationService.formatNotificationDate(notif.dateEnvoi)}
                            </span>
                          </div>
                        ))
                      )}
                    </div>
                  </div>
                )}
              </div>
              
              <button 
                className="btn btn-secondary logout-btn"
                onClick={handleLogout}
              >
                {t('header.logout')}
              </button>
            </div>
          ) : (
            <button 
              className="btn btn-primary login-btn"
              onClick={handleLogin}
            >
              {t('header.login')}
            </button>
          )}
        </div>
      </div>
    </header>
  );
};

export default Header;
