/**
 * CBLOS UI Utilities
 * Helper functions for common UI operations
 */

/**
 * Show loading spinner
 */
function showLoading(containerId) {
  const container = document.getElementById(containerId);
  if (container) {
    container.innerHTML = '<div style="text-align: center; padding: 20px;"><p>Loading...</p></div>';
  }
}

/**
 * Show error message
 */
function showError(containerId, message) {
  const container = document.getElementById(containerId);
  if (container) {
    container.innerHTML = `
      <div class="alert error" style="margin: 20px 0;">
        <strong>Error:</strong> ${message}
      </div>
    `;
  }
}

/**
 * Show success message
 */
function showSuccess(message) {
  const notification = document.createElement('div');
  notification.className = 'alert info';
  notification.textContent = message;
  notification.style.cssText = 'position: fixed; top: 20px; right: 20px; max-width: 400px; z-index: 9999;';
  document.body.appendChild(notification);
  
  setTimeout(() => {
    notification.remove();
  }, 3000);
}

/**
 * Format date to readable format
 */
function formatDate(dateString) {
  if (!dateString) return 'N/A';
  try {
    const date = new Date(dateString);
    return date.toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric'
    });
  } catch (e) {
    return dateString;
  }
}

/**
 * Format currency
 */
function formatCurrency(amount) {
  if (!amount) return '$0.00';
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD'
  }).format(amount);
}

/**
 * Format percentage with 2 decimal places
 */
function formatPercent(value) {
  if (!value) return '0.00%';
  return (parseFloat(value) * 100).toFixed(2) + '%';
}

/**
 * Create a status badge
 */
function getStatusBadge(status) {
  const statusMap = {
    'PENDING': 'pending',
    'APPROVED': 'success',
    'REJECTED': 'error',
    'COMPLETED': 'success',
    'IN_PROGRESS': 'info'
  };

  const className = statusMap[status] || 'info';
  return `<span class="badge badge-${className}">${status}</span>`;
}

/**
 * Create HTML table from data
 */
function createTable(data, columns) {
  if (!data || data.length === 0) {
    return '<p style="text-align: center; color: var(--muted);">No data available</p>';
  }

  let html = '<table class="data-table" style="width: 100%; border-collapse: collapse; margin: 20px 0;">';
  
  // Header
  html += '<thead style="background: var(--brand-primary); color: white;"><tr>';
  columns.forEach(col => {
    html += `<th style="padding: 12px; text-align: left; border: 1px solid #ddd;">${col.label}</th>`;
  });
  html += '</tr></thead>';

  // Body
  html += '<tbody>';
  data.forEach((row, idx) => {
    const bgColor = idx % 2 === 0 ? 'white' : '#f9f9f9';
    html += `<tr style="background: ${bgColor};">`;
    columns.forEach(col => {
      let value = row[col.key];
      if (col.format) {
        value = col.format(value);
      }
      html += `<td style="padding: 12px; border: 1px solid #ddd;">${value || 'N/A'}</td>`;
    });
    html += '</tr>';
  });
  html += '</tbody>';
  html += '</table>';

  return html;
}

/**
 * Clear form
 */
function clearForm(formId) {
  const form = document.getElementById(formId);
  if (form) {
    form.reset();
  }
}

/**
 * Get form data as object
 */
function getFormData(formId) {
  const form = document.getElementById(formId);
  if (!form) return {};
  
  const formData = new FormData(form);
  const data = {};
  
  for (let [key, value] of formData.entries()) {
    data[key] = value;
  }
  
  return data;
}

/**
 * Disable button with loading state
 */
function disableButton(buttonId, loading = true) {
  const button = document.getElementById(buttonId);
  if (button) {
    button.disabled = loading;
    if (loading) {
      button.textContent = 'Loading...';
      button.style.opacity = '0.6';
    }
  }
}

/**
 * Enable button
 */
function enableButton(buttonId, text = null) {
  const button = document.getElementById(buttonId);
  if (button) {
    button.disabled = false;
    if (text) {
      button.textContent = text;
    }
    button.style.opacity = '1';
  }
}

/**
 * Create card HTML
 */
function createCard(title, content, footer = null) {
  let html = `
    <div class="card" style="background: white; border-radius: 8px; padding: 20px; box-shadow: 0 1px 4px rgba(0,0,0,0.1); margin: 15px 0;">
      <h3 style="margin: 0 0 15px 0; color: var(--brand-primary);">${title}</h3>
      <div>${content}</div>
  `;
  
  if (footer) {
    html += `<div style="margin-top: 15px; padding-top: 15px; border-top: 1px solid #eee;">${footer}</div>`;
  }
  
  html += '</div>';
  return html;
}

/**
 * Create form field
 */
function createFormField(name, label, type = 'text', required = false, placeholder = '') {
  const requiredAttr = required ? 'required' : '';
  return `
    <div style="margin-bottom: 15px;">
      <label for="${name}" style="display: block; margin-bottom: 5px; color: var(--muted); font-size: 14px;">
        ${label}${required ? ' <span style="color: red;">*</span>' : ''}
      </label>
      <input 
        type="${type}" 
        id="${name}" 
        name="${name}" 
        placeholder="${placeholder}"
        ${requiredAttr}
        style="width: 100%; padding: 10px 12px; border: 1px solid #d0d5dd; border-radius: 6px; font-size: 14px;"
      />
    </div>
  `;
}

/**
 * Highlight code (for API responses)
 */
function highlightJson(json) {
  if (typeof json === 'string') {
    try {
      json = JSON.parse(json);
    } catch (e) {
      return `<pre style="background: #f5f5f5; padding: 10px; border-radius: 4px; overflow: auto;">${json}</pre>`;
    }
  }
  
  const html = JSON.stringify(json, null, 2)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
  
  return `<pre style="background: #f5f5f5; padding: 10px; border-radius: 4px; overflow: auto; font-size: 12px;">${html}</pre>`;
}

/**
 * Get URL parameter
 */
function getUrlParam(paramName) {
  const params = new URLSearchParams(window.location.search);
  return params.get(paramName);
}

/**
 * Redirect to page
 */
function goToPage(page, params = {}) {
  let url = `/${page}`;
  const queryString = new URLSearchParams(params).toString();
  if (queryString) {
    url += `?${queryString}`;
  }
  window.location.href = url;
}

// CSS for badges and common styles
const styles = `
  <style>
    .badge {
      display: inline-block;
      padding: 4px 8px;
      border-radius: 4px;
      font-size: 12px;
      font-weight: 600;
    }
    .badge-success { background: #d4edda; color: #155724; }
    .badge-error { background: #f8d7da; color: #721c24; }
    .badge-info { background: #d1ecf1; color: #0c5460; }
    .badge-pending { background: #fff3cd; color: #856404; }
    
    .btn {
      padding: 10px 16px;
      border: none;
      border-radius: 6px;
      cursor: pointer;
      font-weight: 600;
      font-size: 14px;
      transition: all 0.3s;
    }
    .btn-primary {
      background: var(--brand-accent);
      color: white;
    }
    .btn-primary:hover {
      background: #009e80;
    }
    .btn-secondary {
      background: #e9ecef;
      color: #333;
    }
    .btn-secondary:hover {
      background: #dee2e6;
    }
  </style>
`;

// Add styles to document
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', () => {
    if (!document.querySelector('style[data-cblos]')) {
      const styleEl = document.createElement('style');
      styleEl.setAttribute('data-cblos', 'true');
      styleEl.innerHTML = styles.match(/<style>(.*?)<\/style>/s)[1];
      document.head.appendChild(styleEl);
    }
  });
} else {
  if (!document.querySelector('style[data-cblos]')) {
    const styleEl = document.createElement('style');
    styleEl.setAttribute('data-cblos', 'true');
    styleEl.innerHTML = styles.match(/<style>(.*?)<\/style>/s)[1];
    document.head.appendChild(styleEl);
  }
}
