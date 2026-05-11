const BASE_URL = '/api';

// Utility: Show Toast
function showToast(message, type = 'success') {
    const container = document.getElementById('toastContainer');
    if (!container) return;
    
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerText = message;
    
    container.appendChild(toast);
    
    setTimeout(() => {
        toast.style.animation = 'slideIn 0.3s ease reverse forwards';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

// Login Logic
const loginForm = document.getElementById('loginForm');
if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const btn = document.getElementById('loginBtn');
        btn.innerText = 'Signing in...';
        btn.disabled = true;

        const data = {
            username: loginForm.username.value.trim(),
            password: loginForm.password.value.trim()
        };

        try {
            const res = await fetch(`${BASE_URL}/auth/login`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });
            const result = await res.json();
            
            if (res.ok) {
                showToast(result.message, 'success');
                // Save user info
                localStorage.setItem('userId', result.userId);
                localStorage.setItem('username', result.username);
                localStorage.setItem('role', result.role);
                localStorage.setItem('token', result.token);
                
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 1000);
            } else {
                showToast(result.message || 'Login failed', 'error');
                btn.innerText = 'Sign In';
                btn.disabled = false;
            }
        } catch (error) {
            showToast('Server error. Please try again.', 'error');
            btn.innerText = 'Sign In';
            btn.disabled = false;
        }
    });
}

// Register Logic
const registerForm = document.getElementById('registerForm');
if (registerForm) {
    registerForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const btn = document.getElementById('registerBtn');
        btn.innerText = 'Creating account...';
        btn.disabled = true;

        const data = {
            fullName: registerForm.fullName.value.trim(),
            username: registerForm.username.value.trim(),
            email: registerForm.email.value.trim(),
            password: registerForm.password.value.trim(),
            role: "STUDENT" // Default role for registration
        };


        if (data.password.length < 6) {
            showToast("Password must be at least 6 characters long.", "error");
            btn.innerText = 'Create Account';
            btn.disabled = false;
            return;
        }

        try {
            const res = await fetch(`${BASE_URL}/auth/register`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });
            
            if (res.ok) {
                const result = await res.json();
                showToast(result.message, 'success');
                // Save user info to auto-login after register
                localStorage.setItem('userId', result.userId);
                localStorage.setItem('username', result.username);
                localStorage.setItem('role', result.role);
                localStorage.setItem('token', result.token);
                
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 1500);
            } else {
                const errorData = await res.json();
                // Check if it's a validation error object or standard business error
                let errorMsg = errorData.message || 'Registration failed';
                if (errorData.errors) {
                    const firstError = Object.values(errorData.errors)[0];
                    errorMsg = firstError;
                }
                showToast(errorMsg, 'error');
                btn.innerText = 'Create Account';
                btn.disabled = false;
            }
        } catch (error) {
            showToast('Server error. Please try again.', 'error');
            btn.innerText = 'Create Account';
            btn.disabled = false;
        }
    });
}
