import React from 'react';
import './Input.css';

const Input = ({ 
  label, 
  type = 'text', 
  value, 
  onChange, 
  error, 
  placeholder, 
  icon, 
  name, 
  disabled = false,
  required = false,
  ...rest   // min, max, et tout autre attribut HTML natif
}) => {
  return (
    <div className="input-group">
      {label && (
        <label htmlFor={name} className="input-label">
          {label} {required && <span className="required">*</span>}
        </label>
      )}
      <div className="input-wrapper-custom">
        {icon && <span className="input-icon-custom">{icon}</span>}
        <input
          type={type}
          id={name}
          name={name}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          className={`custom-input ${error ? 'error' : ''}`}
          disabled={disabled}
          required={required}
          {...rest}
        />
      </div>
      {error && (
        <span className="input-error-message">{error}</span>
      )}
    </div>
  );
};

export default Input;
