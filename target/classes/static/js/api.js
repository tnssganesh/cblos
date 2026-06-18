/**
 * CBLOS API Service
 * Provides functions to call backend REST APIs
 */

const API_BASE_URL = '/api';

/**
 * Generic API call function
 */
async function apiCall(method, endpoint, data = null) {
  const url = `${API_BASE_URL}${endpoint}`;
  const options = {
    method: method,
    headers: {
      'Content-Type': 'application/json',
    }
  };

  if (data) {
    options.body = JSON.stringify(data);
  }

  try {
    const response = await fetch(url, options);
    
    if (!response.ok) {
      const error = await response.text();
      throw new Error(`API Error (${response.status}): ${error}`);
    }

    return await response.json();
  } catch (error) {
    console.error('API Error:', error);
    throw error;
  }
}

/**
 * LOAN APPLICATIONS API
 */
const LoanAPI = {
  // Get all loan applications
  getAll: async () => {
    return apiCall('GET', '/loans');
  },

  // Submit new loan application
  submit: async (applicationData) => {
    return apiCall('POST', '/loans/submit', applicationData);
  }
};

/**
 * CREDIT EVALUATION API
 */
const CreditEvalAPI = {
  // Run credit evaluation for an application
  run: async (appId) => {
    return apiCall('POST', `/credit-evaluations/run/${appId}`);
  },

  // Get latest credit evaluation for application
  getLatest: async (appId) => {
    return apiCall('GET', `/credit-evaluations/${appId}/latest`);
  }
};

/**
 * APPROVAL API
 */
const ApprovalAPI = {
  // Process approval for an application
  process: async (appId, level, approved, comments) => {
    const params = new URLSearchParams({
      appId: appId,
      level: level,
      approved: approved,
      comments: comments
    });
    const url = `${API_BASE_URL}/approvals/process?${params.toString()}`;

    try {
      const response = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        }
      });

      if (!response.ok) {
        throw new Error(`API Error (${response.status})`);
      }

      return await response.text();
    } catch (error) {
      console.error('API Error:', error);
      throw error;
    }
  },

  // Retrieve approvals for a specific application ID
  getByApplication: async (appId) => {
    return apiCall('GET', `/approvals/status/${appId}`);
  },

  // Check if Level 2 approval is required for an application
  isLevel2Required: async (appId) => {
    return apiCall('GET', `/approvals/needs-level2/${appId}`);
  },

  // Get required final approval level and risk band for an application
  getRequiredLevel: async (appId) => {
    return apiCall('GET', `/approvals/required-level/${appId}`);
  }
};

/**
 * DOCUMENT API
 */
const DocumentAPI = {
  // Upload actual document file
  upload: async (appId, documentType, file) => {
    const formData = new FormData();
    formData.append('appId', appId);
    formData.append('documentType', documentType);
    formData.append('file', file);

    const response = await fetch(`${API_BASE_URL}/documents/upload`, {
      method: 'POST',
      body: formData
    });

    if (!response.ok) {
      throw new Error(await response.text());
    }

    return await response.json();
  },

  // Link document to application
  link: async (appId, documentName) => {
    const params = new URLSearchParams({
      appId: appId,
      documentName: documentName
    });
    const url = `${API_BASE_URL}/documents/link?${params.toString()}`;
    
    try {
      const response = await fetch(url, {
        method: 'POST'
      });
      
      if (!response.ok) {
        throw new Error(`API Error (${response.status})`);
      }
      
      return await response.text();
    } catch (error) {
      console.error('API Error:', error);
      throw error;
    }
  },

  // Get documents for application
  getByApplication: async (appId) => {
    return apiCall('GET', `/documents/application/${appId}`);
  },

  // Get all uploaded documents (manager/director/admin)
  getAllUploaded: async () => {
    return apiCall('GET', '/documents/all-uploaded');
  },

  // Get required checklist for an application
  getChecklist: async (appId) => {
    return apiCall('GET', `/documents/checklist/${appId}`);
  },

  // Review a document as manager/admin
  review: async (documentId, approved, comments = '') => {
    const params = new URLSearchParams({
      approved: approved,
      comments: comments
    });
    const response = await fetch(`${API_BASE_URL}/documents/review/${documentId}?${params.toString()}`, {
      method: 'POST'
    });

    if (!response.ok) {
      throw new Error(await response.text());
    }

    return await response.json();
  }
};

/**
 * DISBURSEMENT API
 */
const DisbursementAPI = {
  // Initiate disbursement
  initiate: async (appId, amount, months, annualRate) => {
    return apiCall('POST', '/disbursements/initiate', {
      appId,
      amount,
      months,
      annualRate
    });
  },

  // Get disbursements by application
  getByApplication: async (appId) => {
    return apiCall('GET', `/disbursements/track/${appId}`);
  }
};

/**
 * REPORTS API
 */
const ReportsAPI = {
  // Get disbursement report
  getDisbursementReport: async () => {
    return apiCall('GET', '/reports/disbursements');
  },

  // Get loan status statistics
  getLoanStatusStats: async () => {
    return apiCall('GET', '/reports/loan-status-stats');
  },

  // Get disbursement summary
  getDisbursementSummary: async () => {
    return apiCall('GET', '/reports/disbursement-summary');
  }
};

// Export for use in other scripts
if (typeof module !== 'undefined' && module.exports) {
  module.exports = {
    apiCall,
    LoanAPI,
    CreditEvalAPI,
    ApprovalAPI,
    DocumentAPI,
    DisbursementAPI,
    ReportsAPI
  };
}
