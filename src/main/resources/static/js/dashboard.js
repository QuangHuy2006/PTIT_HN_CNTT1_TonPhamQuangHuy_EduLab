const BASE_URL = '/api';

// Check auth
const userId = localStorage.getItem('userId');
const username = localStorage.getItem('username');
const role = localStorage.getItem('role');
const token = localStorage.getItem('token');

if (!token) {
    window.location.href = '/login';
}

// Set role class for body theme
document.body.className = `role-${role.toLowerCase()}`;

document.getElementById('welcomeText').innerText = `Welcome, ${username}`;

// Anime.js Global Init
function init3DAnimations() {
    anime({
        targets: '#welcomeText',
        opacity: [0, 1],
        translateY: [-40, 0],
        duration: 1400,
        easing: 'easeOutExpo'
    });

    anime({
        targets: '.nav-item',
        opacity: [0, 1],
        translateX: role === 'STUDENT' ? [0, 0] : [-60, 0],
        scale: [0.8, 1],
        duration: 900,
        delay: anime.stagger(60),
        easing: 'easeOutBack'
    });
}

// Utility: Fetch with Auth
async function fetchWithAuth(url, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`,
        ...options.headers
    };
    const res = await fetch(url, { ...options, headers });
    if (res.status === 401) {
        console.error("Unauthorized request to: " + url);
        logout(); // Token expired or invalid
    }
    return res;
}

// Logout
function logout() {
    localStorage.clear();
    window.location.href = '/login';
}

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

// Render Sidebar based on Role
const sidebarMenu = document.getElementById('sidebarMenu');

function renderSidebar() {
    sidebarMenu.innerHTML = '';

    if (role === 'STUDENT') {
        sidebarMenu.innerHTML = `
            <a href="#" class="nav-item active" onclick="loadView('bookSession')"><span>📅</span> Book Session</a>
            <a href="#" class="nav-item" onclick="loadView('studentHistory')"><span>📜</span> History</a>
            <a href="#" class="nav-item" onclick="loadView('equipmentList')"><span>🔬</span> Equipments</a>
            <a href="#" class="nav-item" onclick="loadView('myProfile')"><span>👤</span> Profile</a>
        `;
    } else if (role === 'LECTURER') {
        sidebarMenu.innerHTML = `
            <a href="#" class="nav-item active" onclick="loadView('pendingSessions')"><span>⏳</span> Sessions</a>
            <a href="#" class="nav-item" onclick="loadView('equipmentList')"><span>📦</span> Equipments</a>
            <a href="#" class="nav-item" onclick="loadView('myProfile')"><span>👤</span> Profile</a>
        `;
    } else if (role === 'ADMIN') {
        sidebarMenu.innerHTML = `
            <a href="#" class="nav-item active" onclick="loadView('adminDashboard')"><span>📊</span> Dashboard</a>
            <a href="#" class="nav-item" onclick="loadView('manageUsers')"><span>👥</span> Users</a>
            <a href="#" class="nav-item" onclick="loadView('manageDepartments')"><span>🏢</span> Departments</a>
            <a href="#" class="nav-item" onclick="loadView('manageEquipments')"><span>⚙️</span> Equipments</a>
            <a href="#" class="nav-item" onclick="loadView('pendingBorrowings')"><span>📥</span> Requests</a>
            <a href="#" class="nav-item" onclick="loadView('activeBorrowings')"><span>⏳</span> Active</a>
            <a href="#" class="nav-item" onclick="loadView('borrowingHistory')"><span>📜</span> History</a>
            <a href="#" class="nav-item" onclick="loadView('myProfile')"><span>👤</span> Profile</a>
        `;
    }
    init3DAnimations();
}

// View Loader
async function loadView(viewName) {
    // Update active nav
    document.querySelectorAll('.nav-item').forEach(el => el.classList.remove('active'));
    if (event && event.currentTarget && event.currentTarget.classList.contains('nav-item')) {
        event.currentTarget.classList.add('active');
    }

    const content = document.getElementById('contentArea');
    const title = document.getElementById('pageTitle');
    
    // Animate content out
    await anime({
        targets: content,
        opacity: [1, 0],
        translateY: [0, 20],
        duration: 300,
        easing: 'easeInQuad'
    }).finished;

    content.innerHTML = '<p style="color:var(--text-secondary)">Loading...</p>';

    switch (viewName) {
        case 'equipmentList':
            title.innerText = 'Equipment Catalog';
            await renderEquipments(content, false);
            break;
        case 'manageEquipments':
            title.innerText = 'Manage Equipments (Admin)';
            await renderEquipments(content, true);
            break;
        case 'studentHistory':
            title.innerText = 'My Academic History';
            await renderStudentHistory(content);
            break;
        case 'pendingSessions':
            title.innerText = 'Pending Mentoring Sessions';
            await renderPendingSessions(content);
            break;
        case 'pendingBorrowings':
            title.innerText = 'Pending Equipment Borrowings';
            await renderPendingBorrowings(content);
            break;
        case 'activeBorrowings':
            title.innerText = 'Active Equipment Borrowings';
            await renderActiveBorrowings(content);
            break;
        case 'borrowingHistory':
            title.innerText = 'Total Borrowing History';
            await renderBorrowingHistory(content);
            break;
        case 'manageUsers':
            title.innerText = 'System User Management';
            await renderManageUsers(content);
            break;
        case 'manageDepartments':
            title.innerText = 'Department Management';
            await renderManageDepartments(content);
            break;
        case 'adminDashboard':
            title.innerText = 'Admin Statistics Dashboard';
            await renderDashboardStats(content);
            break;
        case 'myProfile':
            title.innerText = 'My Profile';
            await renderMyProfile(content);
            break;
        case 'bookSession':
        default:
            title.innerText = 'Book Mentoring Session';
            await renderBookSessionForm(content);
            break;
    }

    // Animate content in
    anime({
        targets: content,
        opacity: [0, 1],
        translateY: [20, 0],
        duration: 500,
        easing: 'easeOutExpo'
    });
}

// --- Specific Views ---

// View Equipments
async function renderEquipments(container, isAdmin, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/equipments?page=${page}&size=6`);
        const data = await res.json();
        const equipments = data.content;

        let html = isAdmin ? `<button class="btn btn-primary mb-4" onclick="openAddEquipmentModal()">+ Add New Equipment</button><br><br>` : '';

        if (equipments.length === 0) {
            html += `<p style="color:var(--text-secondary)">No equipments found.</p>`;
        } else {
            html += `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 2rem; perspective: 1000px;">`;
            equipments.forEach(eq => {
                html += `
                    <div class="glass-panel" style="padding: 2rem; display: flex; flex-direction: column; height: 80%;">
                        <h3 style="margin-bottom: 0.75rem; color: var(--accent-color); font-size: 1.4rem;">${eq.name}</h3>
                        <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 1rem;">
                             <span style="background: rgba(255,255,255,0.1); padding: 0.2rem 0.6rem; border-radius: 20px; font-size: 0.8rem;">📍 ${eq.location}</span>
                        </div>
                        <p style="margin-bottom: 1rem; font-size: 1.1rem;">Available: <strong style="color: var(--accent-color); font-size: 1.5rem;">${eq.availableQuantity}</strong> <span style="color: var(--text-secondary); font-size: 0.9rem;">/ ${eq.totalQuantity}</span></p>
                        <p style="color: var(--text-secondary); font-size: 0.95rem; line-height: 1.5; margin-bottom: 2rem;">${eq.description || 'No description provided.'}</p>
                        ${isAdmin ? `
                            <div style="display: flex; gap: 1rem; margin-top: auto;">
                                <button class="btn btn-outline w-full" onclick="openEditEquipmentModal(${eq.equipmentId})">Edit</button>
                                <button class="btn btn-danger w-full" onclick="deleteEquipment(${eq.equipmentId})">Delete</button>
                            </div>
                        ` : ''}
                    </div>
                `;
            });
            html += `</div>`;
            
            // Pagination
            if (data.totalPages > 1) {
                html += `
                    <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                        <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderEquipments(document.getElementById('contentArea'), ${isAdmin}, ${data.number - 1})">Previous</button>
                        <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                        <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderEquipments(document.getElementById('contentArea'), ${isAdmin}, ${data.number + 1})">Next</button>
                    </div>
                `;
            }
        }
        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading equipments.</p>`;
    }
}



async function renderStudentHistory(container, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/sessions/student/${userId}/history?page=${page}&size=6`);
        const data = await res.json();
        const sessions = data.content;

        if (sessions.length === 0) {
            container.innerHTML = `<p style="color:var(--text-secondary)">No completed sessions found.</p>`;
            return;
        }

        let html = `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 1.5rem; perspective: 1000px;">`;
        sessions.forEach(s => {
            let evalStatusText = s.status;
            let evalBadgeClass = 'badge-warning';

            if (s.status === 'COMPLETED') {
                evalStatusText = 'Evaluated & Paid';
                evalBadgeClass = 'badge-success';
            } else if (s.status === 'PENDING_PAYMENT') {
                evalStatusText = 'Evaluated - Payment Required';
                evalBadgeClass = 'badge-info';
            } else if (s.status === 'SCHEDULED') {
                evalStatusText = 'Upcoming';
                evalBadgeClass = 'badge-accent';
            }
            
            let borrowStatusText = 'No Equipment';
            let borrowBadgeClass = 'badge-outline';
            if (s.borrowingStatus === 'PENDING') {
                borrowStatusText = 'Borrowing Pending';
                borrowBadgeClass = 'badge-warning';
            } else if (s.borrowingStatus === 'BORROWED') {
                borrowStatusText = 'Equipment Borrowed';
                borrowBadgeClass = 'badge-accent';
            } else if (s.borrowingStatus === 'RETURNED') {
                borrowStatusText = 'Equipment Returned';
                borrowBadgeClass = 'badge-success';
            } else if (s.borrowingStatus === 'LATE') {
                borrowStatusText = 'Equipment Late';
                borrowBadgeClass = 'badge-danger';
            }

            html += `
                <div class="glass-panel" style="padding: 2rem; border-left: 6px solid ${s.status === 'COMPLETED' ? 'var(--success)' : 'var(--accent-color)'};">
                    <h3 style="margin-bottom: 0.75rem; font-size: 1.3rem;">Session with ${s.lecturerName}</h3>
                    <div style="color: var(--text-secondary); font-size: 0.95rem; margin-bottom: 1rem;">
                        <p>📅 ${s.sessionDate}</p>
                        <p>⏰ ${s.startTime} - ${s.endTime}</p>
                    </div>
                    <div style="display: flex; gap: 0.5rem; flex-wrap: wrap; margin-bottom: 1.5rem;">
                        <span class="badge ${evalBadgeClass}" style="padding: 0.4rem 0.8rem; border-radius: 12px; font-weight: 700;">Eval: ${evalStatusText}</span>
                        <span class="badge ${borrowBadgeClass}" style="padding: 0.4rem 0.8rem; border-radius: 12px; font-weight: 700;">Equip: ${borrowStatusText}</span>
                    </div>
                    <div style="display: flex; gap: 1rem;">
                        ${s.status === 'COMPLETED' ? `<button class="btn btn-outline w-full" onclick="viewEvaluation(${s.sessionId})">View Details</button>` : ''}
                        ${s.status === 'PENDING_PAYMENT' ? `
                            <button class="btn btn-primary w-full" onclick="startPaymentFlow(${s.sessionId})">Pay Now</button>
                            <button class="btn btn-outline w-full" onclick="viewEvaluation(${s.sessionId})">View Eval</button>
                        ` : ''}
                        ${s.status === 'SCHEDULED' ? `<button class="btn btn-danger w-full" onclick="cancelSession(${s.sessionId})">Cancel Session</button>` : ''}
                    </div>
                </div>
            `;
        });
        html += `</div>`;

        // Pagination
        if (data.totalPages > 1) {
            html += `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderStudentHistory(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderStudentHistory(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
            `;
        }

        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading history.</p>`;
    }
}

// Student Book Session Form
async function renderBookSessionForm(container) {
    // Fetch departments
    const resDept = await fetchWithAuth(`${BASE_URL}/metadata/departments`);
    const departments = await resDept.json();

    let deptOptions = departments.map(d => `<option value="${d.deptId}">${d.deptName}</option>`).join('');

    container.innerHTML = `
        <form id="bookForm" style="max-width: 500px;">
            <div class="form-group">
                <label class="form-label">Select Department</label>
                <select id="deptId" class="form-control">
                    <option value="">-- Choose Department --</option>
                    ${deptOptions}
                </select>
            </div>
            <div class="form-group">
                <label class="form-label">Select Lecturer</label>
                <select id="lecturerId" class="form-control" disabled>
                    <option value="">-- Select Department First --</option>
                </select>
            </div>
            <div class="form-group">
                <label class="form-label">Date</label>
                <input type="date" id="sessionDate" class="form-control" min="${new Date().toISOString().split('T')[0]}">
            </div>
            <div style="display: flex; gap: 1rem;">
                <div class="form-group w-full">
                    <label class="form-label">Start Time (1-hour slots)</label>
                    <select id="startTime" class="form-control">
                        <option value="">-- Select Date First --</option>
                    </select>
                </div>
                <div class="form-group w-full">
                    <label class="form-label">End Time</label>
                    <input type="time" id="endTime" class="form-control" readonly>
                </div>
            </div>
            <div class="form-group">
                <label class="form-label">Notes / Topic (Optional)</label>
                <textarea id="notes" class="form-control" rows="3"></textarea>
            </div>
            <button type="submit" class="btn btn-primary">Book Session</button>
        </form>
    `;

    const deptSelect = document.getElementById('deptId');
    const lectSelect = document.getElementById('lecturerId');

    deptSelect.addEventListener('change', async () => {
        const dId = deptSelect.value;
        if (!dId) {
            lectSelect.innerHTML = '<option value="">-- Select Department First --</option>';
            lectSelect.disabled = true;
            return;
        }

        const resLect = await fetchWithAuth(`${BASE_URL}/metadata/departments/${dId}/lecturers`);
        const lecturers = await resLect.json();

        lectSelect.innerHTML = lecturers.map(l => `<option value="${l.lecturerId}">${l.name} (${l.specialization || 'N/A'})</option>`).join('');
        lectSelect.disabled = false;
    });

    const dateInput = document.getElementById('sessionDate');
    const startSelect = document.getElementById('startTime');
    const endInput = document.getElementById('endTime');

    function updateTimeSlots() {
        const selectedDate = dateInput.value;
        if (!selectedDate) return;

        const now = new Date();
        const isToday = selectedDate === now.toISOString().split('T')[0];
        const currentHour = now.getHours();

        startSelect.innerHTML = '<option value="">-- Select Time --</option>';
        
        // Define slots from 7 AM to 9 PM (ending at 10 PM)
        for (let h = 7; h <= 21; h++) {
            if (isToday && h <= currentHour) continue; // Skip past hours if today

            const timeValue = `${h.toString().padStart(2, '0')}:00`;
            const displayValue = `${h.toString().padStart(2, '0')}:00`;
            startSelect.innerHTML += `<option value="${timeValue}">${displayValue}</option>`;
        }
    }

    dateInput.addEventListener('change', updateTimeSlots);

    startSelect.addEventListener('change', () => {
        const start = startSelect.value;
        if (!start) {
            endInput.value = '';
            return;
        }
        const hour = parseInt(start.split(':')[0]);
        const endHour = (hour + 1).toString().padStart(2, '0');
        endInput.value = `${endHour}:00`;
    });

    document.getElementById('bookForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = {
            studentId: parseInt(userId),
            lecturerId: parseInt(document.getElementById('lecturerId').value),
            sessionDate: document.getElementById('sessionDate').value,
            startTime: document.getElementById('startTime').value ? document.getElementById('startTime').value + ":00" : null,
            endTime: document.getElementById('endTime').value ? document.getElementById('endTime').value + ":00" : null,
            notes: document.getElementById('notes').value
        };

        try {
            const res = await fetchWithAuth(`${BASE_URL}/sessions`, {
                method: 'POST',
                body: JSON.stringify(data)
            });
            if (res.ok) {
                const session = await res.json();
                if (session.status === 'PENDING_PAYMENT') {
                    showToast("Redirecting to payment gateway...", "info");
                    startPaymentFlow(session.sessionId);
                } else {
                    showToast("Session booked successfully!", "success");
                    loadView('studentHistory');
                }
            } else {
                const result = await res.json();
                showToast(result.message || "Conflict or invalid data", "error");
            }
        } catch (error) {
            console.error("Booking error:", error);
            showToast("Server error", "error");
        }
    });
}

async function renderPendingSessions(container, page = 0) {
    try {
        const resStats = await fetchWithAuth(`${BASE_URL}/sessions/lecturer/${userId}/stats`);
        const stats = await resStats.json();

        const res = await fetchWithAuth(`${BASE_URL}/sessions/lecturer/${userId}/pending?page=${page}&size=6`);
        const data = await res.json();
        const sessions = data.content;

        let html = `
            <div class="glass-panel" style="padding: 1.5rem; margin-bottom: 2rem; border-left: 4px solid #f59e0b; display: flex; align-items: center; gap: 2rem;">
                <div style="font-size: 2.5rem;">⏳</div>
                <div>
                    <h3 style="margin: 0; color: #f59e0b;">Pending Sessions Status</h3>
                    <p style="margin: 0.5rem 0 0; opacity: 0.8;">You have <strong>${stats.pendingSessionCount || 0}</strong> sessions waiting for payment/confirmation.</p>
                </div>
            </div>
        `;

        if (sessions.length === 0) {
            html += `<p style="color:var(--text-secondary)">No sessions scheduled.</p>`;
            container.innerHTML = html;
            return;
        }

        html += `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 1.5rem; perspective: 1000px;">`;
        sessions.forEach(s => {
            const isScheduled = s.status === 'SCHEDULED';
            const statusBadge = isScheduled ? 
                `<span class="badge badge-success">Ready to Evaluate</span>` : 
                `<span class="badge badge-warning">Waiting for Payment</span>`;

            html += `
                <div class="glass-panel" style="padding: 2rem; border-left: 6px solid ${isScheduled ? 'var(--success)' : '#f59e0b'};">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 1rem;">
                        <h3 style="margin: 0; font-size: 1.3rem;">Student: ${s.studentName}</h3>
                        ${statusBadge}
                    </div>
                    <div style="color: var(--text-secondary); font-size: 0.95rem; margin-bottom: 1rem;">
                        <p>📅 ${s.sessionDate}</p>
                        <p>⏰ ${s.startTime} - ${s.endTime}</p>
                    </div>
                    <p style="font-size: 1rem; margin-bottom: 2rem; padding: 1rem; background: rgba(255,255,255,0.03); border-radius: 12px;"><strong>Topic:</strong> ${s.topic || 'No topic provided.'}</p>
                    <button class="btn btn-primary w-full" ${!isScheduled ? 'disabled' : ''} onclick="openEvaluateModal(${s.sessionId})">
                        ${isScheduled ? 'Complete & Evaluate' : 'Waiting for Student'}
                    </button>
                </div>
            `;
        });
        html += `</div>`;

        // Pagination
        if (data.totalPages > 1) {
            html += `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderPendingSessions(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderPendingSessions(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
            `;
        }

        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading sessions. Make sure you have a Lecturer Profile set up.</p>`;
    }
}

// View Evaluation details (Student)
async function viewEvaluation(sessionId) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/evaluations/session/${sessionId}`);
        if (res.ok) {
            const ev = await res.json();
            let eqHtml = '';
            if (ev.borrowedEquipments && ev.borrowedEquipments.length > 0) {
                eqHtml = '<h4>Assigned Equipments:</h4><ul style="padding-left: 1.5rem; margin-top: 0.5rem; color: var(--text-secondary)">';
                ev.borrowedEquipments.forEach(eq => {
                    eqHtml += `<li>${eq.name} (Qty: ${eq.quantity})</li>`;
                });
                eqHtml += '</ul>';
            } else {
                eqHtml = '<p style="color: var(--text-secondary); font-size: 0.9rem;">No equipments assigned.</p>';
            }

            const modalHtml = `
                <h3 style="margin-bottom: 1rem; color: var(--accent-color);">Evaluation Details</h3>
                <p><strong>Rating:</strong> <span style="color: var(--success); font-weight: bold; font-size: 1.2rem;">${ev.rating}/5</span></p>
                <p style="margin: 1rem 0;"><strong>Notes:</strong><br><span style="color: var(--text-secondary)">${ev.notes || 'No notes.'}</span></p>
                <hr style="border: 0; height: 1px; background: var(--glass-border); margin: 1rem 0;">
                ${eqHtml}
                <div style="margin-top: 1.5rem; text-align: right;">
                    <button class="btn btn-outline" onclick="closeModal()">Close</button>
                </div>
            `;
            openModal(modalHtml);
        } else {
            showToast("Evaluation not found", "error");
        }
    } catch (e) {
        showToast("Error loading evaluation", "error");
    }
}

// Modal logic
const modalOverlay = document.getElementById('modalOverlay');
const modalContent = document.getElementById('modalContent');

function openModal(html) {
    modalContent.innerHTML = html;
    modalOverlay.classList.remove('hidden');
}

function closeModal() {
    modalOverlay.classList.add('hidden');
}

// Admin Pending Borrowings
async function renderPendingBorrowings(container, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/borrowings/pending?page=${page}&size=6`);
        const data = await res.json();
        const records = data.content;

        if (records.length === 0) {
            container.innerHTML = `<p style="color:var(--text-secondary)">No pending borrowings.</p>`;
            return;
        }

        let html = `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 1.5rem; perspective: 1000px;">`;
        records.forEach(r => {
            html += `
                <div class="glass-panel" style="padding: 2rem; border-left: 6px solid #f59e0b;">
                    <h3 style="margin-bottom: 1rem;">Borrow ID: #${r.borrowId}</h3>
                    <div style="margin-bottom: 2rem;">
                        <span class="badge" style="background: #f59e0b; color: white; padding: 0.4rem 0.8rem; border-radius: 12px; font-weight: 700;">${r.status}</span>
                    </div>
                    <button class="btn btn-primary w-full" onclick="confirmBorrowing(${r.borrowId})">Confirm & Allocate</button>
                </div>
            `;
        });
        html += `</div>`;

        // Pagination
        if (data.totalPages > 1) {
            html += `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderPendingBorrowings(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderPendingBorrowings(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
            `;
        }

        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading borrowings.</p>`;
    }
}

async function confirmBorrowing(borrowId) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/borrowings/confirm`, {
            method: 'POST',
            body: JSON.stringify({ recordId: borrowId })
        });
        const result = await res.json();
        if (res.ok) {
            showToast(result.message, "success");
            loadView('pendingBorrowings'); // Refresh
        } else {
            showToast(result.message || "Failed to confirm", "error");
        }
    } catch (error) {
        showToast("Server error", "error");
    }
}

async function startPaymentFlow(sessionId) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/payment/create`, {
            method: 'POST',
            body: JSON.stringify({ sessionId: sessionId })
        });
        const payReq = await res.json();

        // Simulating redirect to payment gateway via Modal
        renderPaymentGateway(payReq);
    } catch (e) {
        showToast("Failed to initiate payment", "error");
    }
}

function renderPaymentGateway(payReq) {
    const { transactionRef, amount, qrUrl, bankId, accountNo, accountName } = payReq;
    const modalHtml = `
        <div style="text-align: center; padding: 1rem;">
            <div style="background: white; padding: 1.5rem; border-radius: 12px; margin-bottom: 2rem; box-shadow: 0 10px 30px rgba(0,0,0,0.2);">
                <img src="https://ollama.com/public/openclaw_ollama.png" style="height: 40px; margin-bottom: 1rem;">
                <h2 style="color: #005baa; margin-bottom: 0.5rem;">Thanh toán qua VietQR</h2>
                <p style="color: #666;">Quét mã bằng ứng dụng ngân hàng của bạn</p>
            </div>

            <div style="margin-bottom: 2rem; background: white; padding: 1rem; border-radius: 12px; display: inline-block;">
                <img src="${qrUrl}" style="width: 250px; height: 250px; border: 1px solid #eee;">
            </div>

            <div class="glass-panel" style="background: rgba(255,255,255,0.05); padding: 1.5rem; text-align: left; margin-bottom: 2rem; font-size: 0.9rem;">
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.5rem;">
                    <span style="opacity: 0.7;">Ngân hàng:</span>
                    <strong>${bankId}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.5rem;">
                    <span style="opacity: 0.7;">Số tài khoản:</span>
                    <strong>${accountNo}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.5rem;">
                    <span style="opacity: 0.7;">Chủ tài khoản:</span>
                    <strong>${accountName}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.5rem;">
                    <span style="opacity: 0.7;">Số tiền:</span>
                    <strong style="color: var(--accent-color);">${amount.toLocaleString()} VND</strong>
                </div>
                <div style="display: flex; justify-content: space-between;">
                    <span style="opacity: 0.7;">Nội dung:</span>
                    <strong>MENTOR${payReq.sessionId}</strong>
                </div>
            </div>

            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1rem;">
                <button class="btn btn-success" onclick="completePayment('${transactionRef}', '00')">Tôi đã chuyển khoản</button>
                <button class="btn btn-danger" onclick="completePayment('${transactionRef}', '99')">Hủy thanh toán</button>
            </div>
            <p style="margin-top: 1.5rem; font-size: 0.8rem; opacity: 0.5;">Lưu ý: Hệ thống sẽ tự động xác nhận sau khi nhận được tiền (Mô phỏng bằng nút bấm).</p>
        </div>
    `;
    openModal(modalHtml);
}

async function completePayment(ref, code) {
    closeModal();
    showToast("Processing payment result...", "info");

    try {
        const res = await fetchWithAuth(`${BASE_URL}/payment/callback?ref=${ref}&responseCode=${code}`);
        const result = await res.json();

        if (result.status === 'SUCCESS') {
            showToast(result.message, "success");
            loadView('studentHistory');
        } else {
            showToast(result.message, "error");
            loadView('studentHistory'); // Will show as CANCELLED
        }
    } catch (e) {
        showToast("Error processing payment callback", "error");
    }
}

async function renderActiveBorrowings(container, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/borrowings/active?page=${page}&size=6`);
        const data = await res.json();
        const records = data.content;

        if (records.length === 0) {
            container.innerHTML = `<p style="color:var(--text-secondary)">No active borrowings.</p>`;
            return;
        }

        let html = `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 1.5rem; perspective: 1000px;">`;
        records.forEach(r => {
            const detailText = r.details.map(d => `${d.equipmentName} (x${d.quantity})`).join(', ');
            const statusClass = r.status === 'LATE' ? 'badge-danger' : 'badge-success';

            html += `
                <div class="glass-panel" style="padding: 2rem; border-left: 6px solid var(--accent-color);">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 1.5rem;">
                        <h3 style="margin: 0;">#${r.borrowId}</h3>
                        <span class="badge ${statusClass}" style="padding: 0.4rem 0.8rem; border-radius: 12px; font-weight: 700;">${r.status}</span>
                    </div>
                    <p style="margin-bottom: 1rem; font-size: 1.1rem;">Student: <strong>${r.studentName}</strong></p>
                    <p style="color: var(--text-secondary); font-size: 0.95rem; margin-bottom: 2rem; padding: 1rem; background: rgba(255,255,255,0.03); border-radius: 12px;">Items: ${detailText}</p>
                    <button class="btn btn-outline w-full" onclick="processReturn(${r.borrowId})">Mark as Returned</button>
                </div>
            `;
        });
        html += `</div>`;

        // Pagination
        if (data.totalPages > 1) {
            html += `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderActiveBorrowings(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderActiveBorrowings(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
            `;
        }

        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading active borrowings.</p>`;
    }
}

async function processReturn(borrowId) {
    if (!confirm("Confirm that all items in this record have been returned?")) return;
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/borrowings/${borrowId}/return`, {
            method: 'POST'
        });
        const result = await res.json();
        if (res.ok) {
            showToast(result.message, "success");
            loadView('activeBorrowings'); // Refresh
        } else {
            showToast(result.message || "Failed to process return", "error");
        }
    } catch (error) {
        showToast("Server error", "error");
    }
}

async function renderBorrowingHistory(container, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/borrowings/history?page=${page}&size=6`);
        const data = await res.json();
        const records = data.content;

        if (records.length === 0) {
            container.innerHTML = `<p style="color:var(--text-secondary)">No borrowing history found.</p>`;
            return;
        }

        let html = `<div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 1.5rem; perspective: 1000px;">`;
        records.forEach(r => {
            const detailText = r.details.map(d => `${d.equipmentName} (x${d.quantity})`).join(', ');
            let badgeClass = 'badge-outline';
            if (r.status === 'RETURNED') badgeClass = 'badge-success';
            else if (r.status === 'BORROWED') badgeClass = 'badge-accent';
            else if (r.status === 'LATE') badgeClass = 'badge-danger';
            else if (r.status === 'PENDING') badgeClass = 'badge-warning';

            html += `
                <div class="glass-panel" style="padding: 2rem; border-left: 6px solid var(--glass-border);">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 1.5rem;">
                        <h3 style="margin: 0;">#${r.borrowId}</h3>
                        <span class="badge ${badgeClass}" style="padding: 0.4rem 0.8rem; border-radius: 12px; font-weight: 700;">${r.status}</span>
                    </div>
                    <p style="margin-bottom: 0.5rem; font-size: 1.1rem;">Student: <strong>${r.studentName}</strong></p>
                    <p style="color: var(--text-secondary); font-size: 0.9rem; margin-bottom: 1rem;">
                        📅 Borrowed: ${r.borrowDate.split('T')[0]}<br>
                        ${r.returnedDate ? `✅ Returned: ${r.returnedDate.split('T')[0]}` : '⏳ Not yet returned'}
                    </p>
                    <p style="color: var(--text-secondary); font-size: 0.95rem; padding: 1rem; background: rgba(255,255,255,0.03); border-radius: 12px;">Items: ${detailText}</p>
                </div>
            `;
        });
        html += `</div>`;

        if (data.totalPages > 1) {
            html += `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderBorrowingHistory(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderBorrowingHistory(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
            `;
        }
        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading history.</p>`;
    }
}

// Init
renderSidebar();
// Load default view
if (role === 'STUDENT') loadView('bookSession');
else if (role === 'LECTURER') loadView('pendingSessions');
else if (role === 'ADMIN') loadView('adminDashboard');

async function renderDashboardStats(container) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/dashboard/stats`);
        const stats = await res.json();

        let html = `
            <div class="stats-grid" style="display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 1.5rem; margin-bottom: 2rem;">
                <div class="glass-panel" style="padding: 1.5rem; text-align: center; border-left: 4px solid var(--accent-color);">
                    <p style="opacity: 0.7; font-size: 0.9rem;">Total Revenue</p>
                    <h2 style="font-size: 2rem; color: var(--accent-color);">${stats.totalRevenue ? stats.totalRevenue.toLocaleString() : 0} VND</h2>
                </div>
                <div class="glass-panel" style="padding: 1.5rem; text-align: center; border-left: 4px solid var(--success);">
                    <p style="opacity: 0.7; font-size: 0.9rem;">Successful Payments</p>
                    <h2 style="font-size: 2rem; color: var(--success);">${stats.totalSuccessfulPayments || 0}</h2>
                </div>
                <div class="glass-panel" style="padding: 1.5rem; text-align: center; border-left: 4px solid var(--student-theme);">
                    <p style="opacity: 0.7; font-size: 0.9rem;">Scheduled Sessions</p>
                    <h2 style="font-size: 2rem; color: var(--student-theme);">${stats.statusCounts.SCHEDULED || 0}</h2>
                </div>
                <div class="glass-panel" style="padding: 1.5rem; text-align: center; border-left: 4px solid #f59e0b;">
                    <p style="opacity: 0.7; font-size: 0.9rem;">Pending Sessions</p>
                    <h2 style="font-size: 2rem; color: #f59e0b;">${stats.pendingSessionCount || 0}</h2>
                </div>
                <div class="glass-panel" style="padding: 1.5rem; text-align: center; border-left: 4px solid #f43f5e;">
                    <p style="opacity: 0.7; font-size: 0.9rem;">Pending Borrowings</p>
                    <h2 style="font-size: 2rem; color: #f43f5e;">${stats.pendingBorrowingCount || 0}</h2>
                </div>
            </div>

            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 2rem;">
                <div class="glass-panel" style="padding: 1.5rem;">
                    <h3 style="color: var(--accent-color); margin-bottom: 1rem; display: flex; align-items: center; gap: 0.5srem;">
                        <span class="material-icons">trending_up</span> Top Lecturers
                    </h3>
                    <ul style="list-style: none; padding: 0;">
                        ${stats.topLecturers.map((l, i) => `
                            <li style="display: flex; justify-content: space-between; padding: 0.8rem 0; border-bottom: 1px solid rgba(255,255,255,0.1);">
                                <span>${i + 1}. ${l.name}</span>
                                <strong style="color: var(--success)">${l.count} sessions</strong>
                            </li>
                        `).join('')}
                    </ul>
                </div>
                
                <div class="glass-panel" style="padding: 1.5rem;">
                    <h3 style="color: var(--accent-color); margin-bottom: 1rem; display: flex; align-items: center; gap: 0.5rem;">
                        <span class="material-icons">inventory_2</span> Most Used Equipment
                    </h3>
                    <ul style="list-style: none; padding: 0;">
                        ${stats.topEquipments.map((e, i) => `
                            <li style="display: flex; justify-content: space-between; padding: 0.8rem 0; border-bottom: 1px solid rgba(255,255,255,0.1);">
                                <span>${i + 1}. ${e.name}</span>
                                <strong style="color: var(--accent-color)">${e.totalBorrowed} items</strong>
                            </li>
                        `).join('')}
                    </ul>
                </div>

                <div class="glass-panel" style="padding: 1.5rem;">
                    <h3 style="color: var(--accent-color); margin-bottom: 1rem;">Sessions by Department</h3>
                    <div style="display: flex; flex-direction: column; gap: 1rem;">
                        ${Object.entries(stats.deptCounts).map(([dept, count]) => `
                            <div>
                                <div style="display: flex; justify-content: space-between; margin-bottom: 0.3rem;">
                                    <span>${dept}</span>
                                    <span>${count}</span>
                                </div>
                                <div style="height: 8px; background: rgba(255,255,255,0.1); border-radius: 4px; overflow: hidden;">
                                    <div style="width: ${Math.min(100, (count / 20) * 100)}%; height: 100%; background: linear-gradient(90deg, var(--accent-color), var(--student-theme)); border-radius: 4px;"></div>
                                </div>
                            </div>
                        `).join('')}
                    </div>
                </div>

                <div class="glass-panel" style="padding: 1.5rem;">
                    <h3 style="color: var(--accent-color); margin-bottom: 1rem;">Session Status Ratio</h3>
                    <ul style="list-style: none; padding: 0;">
                        ${Object.entries(stats.statusCounts).map(([status, count]) => `
                            <li style="display: flex; justify-content: space-between; padding: 0.8rem 0; border-bottom: 1px solid rgba(255,255,255,0.1);">
                                <span class="badge badge-${status.toLowerCase()}">${status}</span>
                                <strong>${count}</strong>
                            </li>
                        `).join('')}
                    </ul>
                </div>
            </div>
        `;
        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<div class="glass-panel" style="padding: 2rem; color:var(--danger)">Error loading statistics.</div>`;
    }
}

async function renderManageUsers(container, page = 0) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/users?page=${page}&size=10`);
        const data = await res.json();
        const users = data.content;

        let html = `
            <div class="glass-panel" style="padding: 2rem;">
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;">
                    <h3 style="color: var(--accent-color);">System User Management</h3>
                    <button class="btn btn-primary" onclick="openAddUserModal()">+ Add New User</button>
                </div>
                <div style="overflow-x: auto;">
                    <table style="width: 100%; border-collapse: collapse;">
                        <thead>
                            <tr style="border-bottom: 2px solid var(--glass-border); text-align: left;">
                                <th style="padding: 1rem;">ID</th>
                                <th style="padding: 1rem;">Username</th>
                                <th style="padding: 1rem;">Full Name</th>
                                <th style="padding: 1rem;">Role</th>
                                <th style="padding: 1rem;">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
        `;

        users.forEach(u => {
            html += `
                <tr style="border-bottom: 1px solid var(--glass-border);">
                    <td style="padding: 1rem;">#${u.userId}</td>
                    <td style="padding: 1rem;"><strong>${u.username}</strong></td>
                    <td style="padding: 1rem;">${u.fullName || 'N/A'}</td>
                    <td style="padding: 1rem;">
                        ${u.role === 'ADMIN' ? `<span class="badge badge-admin">Admin</span>` : ''}
                        ${u.role === 'LECTURER' ? `<span class="badge badge-lecturer">Lecturer</span>` : ''}
                        ${u.role === 'STUDENT' ? `<span class="badge badge-student">Student</span>` : ''}
                    </td>
                    <td style="padding: 1rem;">
                        <div style="display: flex; gap: 0.5rem;">
                            <button class="btn btn-outline" style="padding: 0.3rem 0.6rem; font-size: 0.8rem;" onclick="openEditUserModal(${u.userId}, '${u.role}')">Edit</button>
                            <button class="btn btn-danger" style="padding: 0.3rem 0.6rem; font-size: 0.8rem;" onclick="deleteUser(${u.userId})">Delete</button>
                        </div>
                    </td>
                </tr>
            `;
        });

        html += `
                        </tbody>
                    </table>
                </div>
                <!-- Pagination Controls -->
                ${data.totalPages > 1 ? `
                <div style="margin-top: 2rem; display: flex; justify-content: center; gap: 0.5rem; align-items: center;">
                    <button class="btn btn-outline" ${data.first ? 'disabled' : ''} onclick="renderManageUsers(document.getElementById('contentArea'), ${data.number - 1})">Previous</button>
                    <span style="color: var(--text-secondary)">Page ${data.number + 1} of ${data.totalPages}</span>
                    <button class="btn btn-outline" ${data.last ? 'disabled' : ''} onclick="renderManageUsers(document.getElementById('contentArea'), ${data.number + 1})">Next</button>
                </div>
                ` : ''}
            </div>
        `;
        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading users.</p>`;
    }
}

async function openAddUserModal() {
    const resDept = await fetchWithAuth(`${BASE_URL}/metadata/departments`);
    const departments = await resDept.json();
    window.currentDepts = departments; // Store globally for updateSpecOptions

    const deptOptions = departments.map(d => `<option value="${d.deptId}">${d.deptName}</option>`).join('');

    const modalHtml = `
        <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Add New User</h3>
        <form id="addUserForm">
            <div class="form-group">
                <label class="form-label">Username</label>
                <input type="text" id="addUsername" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Password</label>
                <input type="password" id="addPassword" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Full Name</label>
                <input type="text" id="addFullName" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Email</label>
                <input type="email" id="addEmail" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Role</label>
                <select id="addRole" class="form-control" onchange="toggleDeptSelect(this.value)">
                    <option value="STUDENT">STUDENT</option>
                    <option value="LECTURER">LECTURER</option>
                    <option value="ADMIN">ADMIN</option>
                </select>
            </div>
            <div class="form-group hidden" id="deptSelectGroup">
                <div class="mb-4">
                    <label class="form-label">Department</label>
                    <select id="addDeptId" class="form-control" onchange="updateSpecOptions(this.value)">
                        <option value="">-- Choose Department --</option>
                        ${deptOptions}
                    </select>
                </div>
                <div class="mb-4">
                    <label class="form-label">Specialization</label>
                    <select id="addSpecialization" class="form-control">
                        <option value="">-- Select Department First --</option>
                    </select>
                </div>
                <div class="mb-4">
                    <label class="form-label">Office Hours</label>
                    <input type="text" id="addOfficeHours" class="form-control" placeholder="e.g. Mon-Fri 8:00-10:00">
                </div>
            </div>
            <div style="margin-top: 2rem; display: flex; gap: 1rem;">
                <button type="submit" class="btn btn-primary w-full">Create User</button>
                <button type="button" class="btn btn-outline w-full" onclick="closeModal()">Cancel</button>
            </div>
        </form>
    `;
    openModal(modalHtml);

    document.getElementById('addUserForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = {
            username: document.getElementById('addUsername').value,
            password: document.getElementById('addPassword').value,
            fullName: document.getElementById('addFullName').value,
            email: document.getElementById('addEmail').value,
            role: document.getElementById('addRole').value,
            deptId: document.getElementById('addDeptId') ? document.getElementById('addDeptId').value : "",
            specialization: document.getElementById('addSpecialization') ? document.getElementById('addSpecialization').value : "",
            officeHours: document.getElementById('addOfficeHours') ? document.getElementById('addOfficeHours').value : ""
        };

        try {
            const res = await fetchWithAuth(`${BASE_URL}/admin/users`, {
                method: 'POST',
                body: JSON.stringify(data)
            });
            if (res.ok) {
                showToast("User created successfully", "success");
                closeModal();
                loadView('manageUsers');
            } else {
                const err = await res.json();
                showToast(err.message || "Failed to create user", "error");
            }
        } catch (error) {
            showToast("Server error", "error");
        }
    });
}

function toggleDeptSelect(role) {
    const group = document.getElementById('deptSelectGroup');
    if (role === 'LECTURER') group.classList.remove('hidden');
    else group.classList.add('hidden');
}


async function openEditUserModal(id, role) {
    try {
        const resProfile = await fetchWithAuth(`${BASE_URL}/admin/users/${id}/profile`);
        const p = await resProfile.json();

        let lect = null;
        let departments = [];
        if (role === 'LECTURER') {
            const resLect = await fetchWithAuth(`${BASE_URL}/admin/users/${id}/lecturer-info`);
            lect = await resLect.json();
            const resDept = await fetchWithAuth(`${BASE_URL}/metadata/departments`);
            departments = await resDept.json();
            window.editDepts = departments;
        }

        let deptOptions = departments.map(d => `<option value="${d.deptId}" ${lect && lect.department && d.deptId === lect.department.deptId ? 'selected' : ''}>${d.deptName}</option>`).join('');

        const modalHtml = `
            <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Edit User: ${p.fullName || 'User'}</h3>
            <form id="editUserForm">
                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1rem;">
                    <div class="form-group">
                        <label class="form-label">Full Name ${role === 'LECTURER' ? '<small>(Lecturer managed)</small>' : ''}</label>
                        <input type="text" id="editFullName" class="form-control" value="${p.fullName || ''}" ${role === 'LECTURER' ? 'readonly style="background: rgba(255,255,255,0.05)"' : ''}>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Email ${role === 'LECTURER' ? '<small>(Lecturer managed)</small>' : ''}</label>
                        <input type="email" id="editEmail" class="form-control" value="${p.email || ''}" ${role === 'LECTURER' ? 'readonly style="background: rgba(255,255,255,0.05)"' : ''}>
                    </div>
                </div>
                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1rem;">
                    <div class="form-group">
                        <label class="form-label">Phone</label>
                        <input type="text" id="editPhone" class="form-control" value="${p.phone || ''}">
                    </div>
                    <div class="form-group">
                        <label class="form-label">Address</label>
                        <input type="text" id="editAddress" class="form-control" value="${p.address || ''}">
                    </div>
                </div>

                ${role === 'LECTURER' ? `
                    <hr style="border: 0; border-top: 1px solid var(--glass-border); margin: 1.5rem 0;">
                    <div class="form-group">
                        <label class="form-label">Department</label>
                        <select id="editDeptId" class="form-control" onchange="updateEditSpecOptions(this.value)">
                            <option value="">-- Choose Department --</option>
                            ${deptOptions}
                        </select>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Specialization</label>
                        <select id="editSpecialization" class="form-control">
                            <option value="${lect.specialization || ''}">${lect.specialization || 'Select Specialization'}</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Office Hours</label>
                        <input type="text" id="editOfficeHours" class="form-control" value="${lect.officeHours || ''}">
                    </div>
                ` : ''}

                <div style="margin-top: 2rem; display: flex; gap: 1rem;">
                    <button type="submit" class="btn btn-primary w-full">Save All Changes</button>
                    <button type="button" class="btn btn-outline w-full" onclick="closeModal()">Cancel</button>
                </div>
            </form>
        `;
        openModal(modalHtml);

        // Populate specializations if lecturer
        if (role === 'LECTURER' && lect && lect.department) {
            updateEditSpecOptions(lect.department.deptId, lect.specialization);
        }

        document.getElementById('editUserForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            
            const profileData = {
                fullName: document.getElementById('editFullName').value,
                email: document.getElementById('editEmail').value,
                phone: document.getElementById('editPhone').value,
                address: document.getElementById('editAddress').value
            };

            try {
                // 1. Update Profile
                const resP = await fetchWithAuth(`${BASE_URL}/admin/users/${id}/profile`, {
                    method: 'PUT',
                    body: JSON.stringify(profileData)
                });

                // 2. Update Lecturer Info if applicable
                if (role === 'LECTURER') {
                    const lectData = {
                        deptId: document.getElementById('editDeptId').value,
                        specialization: document.getElementById('editSpecialization').value,
                        officeHours: document.getElementById('editOfficeHours').value
                    };
                    await fetchWithAuth(`${BASE_URL}/admin/users/${id}/lecturer-info`, {
                        method: 'PUT',
                        body: JSON.stringify(lectData)
                    });
                }

                if (resP.ok) {
                    showToast("User updated successfully", "success");
                    closeModal();
                    loadView('manageUsers');
                } else {
                    showToast("Failed to update user", "error");
                }
            } catch (error) {
                showToast("Server error", "error");
            }
        });
    } catch (e) {
        showToast("Error loading user data", "error");
    }
}

async function updateUserRole(id, newRole) {
    if (!confirm(`Change role to ${newRole}?`)) return;
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/users/${id}/role`, {
            method: 'PUT',
            body: JSON.stringify({ role: newRole })
        });
        if (res.ok) {
            showToast("User role updated", "success");
        } else {
            showToast("Failed to update role", "error");
        }
    } catch (e) {
        showToast("Server error", "error");
    }
}

async function deleteUser(id) {
    if (!confirm("Are you sure? This will remove the user and their profile forever.")) return;
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/users/${id}`, { method: 'DELETE' });
        if (res.ok) {
            showToast("User deleted", "success");
            loadView('manageUsers');
        } else {
            showToast("Failed to delete user", "error");
        }
    } catch (e) {
        showToast("Server error", "error");
    }
}

async function cancelSession(sessionId) {
    if (!confirm("Are you sure you want to cancel this session? (Must be > 24h before)")) return;
    try {
        const res = await fetchWithAuth(`${BASE_URL}/sessions/${sessionId}/cancel`, { method: 'PUT' });
        const result = await res.json();
        if (res.ok) {
            showToast("Session cancelled successfully", "success");
            loadView('studentHistory');
        } else {
            showToast(result.message || "Failed to cancel", "error");
        }
    } catch (e) {
        showToast("Server error", "error");
    }
}

// My Profile
async function renderMyProfile(container) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/profiles/me`);
        const p = await res.json();

        container.innerHTML = `
            <form id="profileForm" style="max-width: 500px;">
                <div style="background: rgba(255,255,255,0.05); padding: 1rem; border-radius: 8px; margin-bottom: 1.5rem; border: 1px solid var(--glass-border);">
                    <p style="margin-bottom: 0.5rem;">Username: <strong>${username}</strong></p>
                    <p>Account Type: <span class="badge badge-success">${role}</span></p>
                </div>
                <div class="form-group">
                    <label class="form-label">Full Name</label>
                    <input type="text" id="fullName" class="form-control" value="${p.fullName || ''}">
                </div>
                <div class="form-group">
                    <label class="form-label">Email</label>
                    <input type="email" id="email" class="form-control" value="${p.email || ''}">
                </div>
              
                <button type="submit" class="btn btn-primary">Update Profile</button>
            </form>
        `;

        document.getElementById('profileForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const data = {
                fullName: document.getElementById('fullName').value.trim(),
                email: document.getElementById('email').value.trim(),
                phone: document.getElementById('phone').value.trim(),
                dateOfBirth: document.getElementById('dob').value,
                address: document.getElementById('address').value.trim()
            };


            const updateRes = await fetchWithAuth(`${BASE_URL}/profiles/me`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });

            if (updateRes.ok) {
                showToast("Profile updated successfully!");
            } else {
                showToast("Failed to update profile", "error");
            }
        });
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading profile.</p>`;
    }
}

async function openAddEquipmentModal() {
    const modalHtml = `
        <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Add New Equipment</h3>
        <form id="addEqForm">
            <div class="form-group">
                <label class="form-label">Name</label>
                <input type="text" id="eqName" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Location</label>
                <input type="text" id="eqLocation" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Total Quantity</label>
                <input type="number" id="eqQty" class="form-control" min="1">
            </div>
            <div class="form-group">
                <label class="form-label">Description</label>
                <textarea id="eqDesc" class="form-control" rows="2"></textarea>
            </div>
            <div style="margin-top: 2rem; text-align: right;">
                <button type="button" class="btn btn-outline" onclick="closeModal()">Cancel</button>
                <button type="submit" class="btn btn-primary">Save Equipment</button>
            </div>
        </form>
    `;
    openModal(modalHtml);

    document.getElementById('addEqForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = {
            name: document.getElementById('eqName').value.trim() || null,
            location: document.getElementById('eqLocation').value.trim() || null,
            totalQuantity: document.getElementById('eqQty').value ? parseInt(document.getElementById('eqQty').value) : null,
            availableQuantity: document.getElementById('eqQty').value ? parseInt(document.getElementById('eqQty').value) : null,
            description: document.getElementById('eqDesc').value.trim() || null
        };


        try {
            const res = await fetchWithAuth(`${BASE_URL}/equipments`, {
                method: 'POST',
                body: JSON.stringify(data)
            });
            if (res.ok) {
                showToast("Equipment added successfully!");
                closeModal();
                loadView('manageEquipments');
            } else {
                showToast("Failed to add equipment", "error");
            }
        } catch (e) {
            showToast("Server error", "error");
        }
    });
}

async function openEvaluateModal(sessionId) {
    // Fetch equipment list for selection
    const resEq = await fetchWithAuth(`${BASE_URL}/equipments?size=100`); // Fetch many for selection
    const data = await resEq.json();
    const equipments = data.content || data;

    let eqOptions = (Array.isArray(equipments) ? equipments : []).map(eq => `<option value="${eq.equipmentId}">${eq.name} (Available: ${eq.availableQuantity})</option>`).join('');

    const modalHtml = `
        <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Evaluate Mentoring Session</h3>
        <form id="evalForm">
            <div class="form-group">
                <label class="form-label">Competency Score (1-5)</label>
                <input type="number" id="compScore" class="form-control" min="1" max="5">
            </div>
            <div class="form-group">
                <label class="form-label">Comments / Notes</label>
                <textarea id="evalComments" class="form-control" rows="3"></textarea>
            </div>
            <hr style="margin: 1.5rem 0; border-color: var(--glass-border);">
            <h4 style="margin-bottom: 1rem;">Assign Equipment</h4>
            <div id="equipmentAssignments">
                <div style="display: flex; gap: 0.5rem; margin-bottom: 0.5rem;">
                    <select class="form-control eq-select" style="flex: 2;">
                        <option value="">-- No Equipment --</option>
                        ${eqOptions}
                    </select>
                    <input type="number" class="form-control eq-qty" placeholder="Qty" min="1" style="flex: 1;">
                </div>
            </div>
            <button type="button" class="btn btn-outline" style="font-size: 0.8rem; padding: 0.2rem 0.5rem;" onclick="addEqRow()">+ Add More</button>

            <div style="margin-top: 2rem; text-align: right;">
                <button type="button" class="btn btn-outline" onclick="closeModal()">Cancel</button>
                <button type="submit" class="btn btn-primary">Complete & Save</button>
            </div>
        </form>
    `;
    openModal(modalHtml);

    // Global function for the dynamic button
    window.addEqRow = () => {
        const div = document.createElement('div');
        div.style = "display: flex; gap: 0.5rem; margin-bottom: 0.5rem;";
        div.innerHTML = `
            <select class="form-control eq-select" style="flex: 2;">
                <option value="">-- No Equipment --</option>
                ${eqOptions}
            </select>
            <input type="number" class="form-control eq-qty" placeholder="Qty" min="1" style="flex: 1;">
        `;
        document.getElementById('equipmentAssignments').appendChild(div);
    };

    document.getElementById('evalForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const eqRows = document.querySelectorAll('#equipmentAssignments > div');
        const equipmentItems = [];
        eqRows.forEach(row => {
            const eqId = row.querySelector('.eq-select').value;
            const qty = row.querySelector('.eq-qty').value;
            if (eqId) {
                equipmentItems.push({ 
                    equipmentId: parseInt(eqId), 
                    quantity: qty ? parseInt(qty) : null 
                });
            }
        });

        const data = {
            sessionId: sessionId,
            competencyScore: document.getElementById('compScore').value ? parseInt(document.getElementById('compScore').value) : null,
            comments: document.getElementById('evalComments').value.trim() || null,
            equipmentItems: equipmentItems
        };


        try {
            const res = await fetchWithAuth(`${BASE_URL}/evaluations`, {
                method: 'POST',
                body: JSON.stringify(data)
            });
            if (res.ok) {
                showToast("Session completed and evaluation saved!");
                closeModal();
                loadView('pendingSessions');
            } else {
                const err = await res.json();
                showToast(err.message || "Failed to save evaluation", "error");
            }
        } catch (e) {
            showToast("Server error", "error");
        }
    });
}

async function openEditEquipmentModal(eqId) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/equipments/${eqId}`);
        const eq = await res.json();

        const modalHtml = `
            <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Edit Equipment</h3>
            <form id="editEqForm">
                <div class="form-group">
                    <label class="form-label">Name</label>
                    <input type="text" id="editEqName" class="form-control" value="${eq.name}">
                </div>
                <div class="form-group">
                    <label class="form-label">Location</label>
                    <input type="text" id="editEqLocation" class="form-control" value="${eq.location}">
                </div>
                <div style="display: flex; gap: 1rem;">
                    <div class="form-group w-full">
                        <label class="form-label">Total Quantity</label>
                        <input type="number" id="editEqTotal" class="form-control" value="${eq.totalQuantity}" min="0">
                    </div>
                    <div class="form-group w-full">
                        <label class="form-label">Available Quantity</label>
                        <input type="number" id="editEqAvail" class="form-control" value="${eq.availableQuantity}" min="0">
                    </div>
                </div>
                <div class="form-group">
                    <label class="form-label">Description</label>
                    <textarea id="editEqDesc" class="form-control" rows="2">${eq.description || ''}</textarea>
                </div>
                <div style="margin-top: 2rem; text-align: right;">
                    <button type="button" class="btn btn-outline" onclick="closeModal()">Cancel</button>
                    <button type="submit" class="btn btn-primary">Update Equipment</button>
                </div>
            </form>
        `;
        openModal(modalHtml);

        document.getElementById('editEqForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const data = {
                name: document.getElementById('editEqName').value.trim(),
                location: document.getElementById('editEqLocation').value.trim(),
                totalQuantity: parseInt(document.getElementById('editEqTotal').value),
                availableQuantity: parseInt(document.getElementById('editEqAvail').value),
                description: document.getElementById('editEqDesc').value.trim()
            };


            try {
                const res = await fetchWithAuth(`${BASE_URL}/equipments/${eqId}`, {
                    method: 'PUT',
                    body: JSON.stringify(data)
                });
                if (res.ok) {
                    showToast("Equipment updated successfully!");
                    closeModal();
                    loadView('manageEquipments');
                } else {
                    showToast("Failed to update equipment", "error");
                }
            } catch (e) {
                showToast("Server error", "error");
            }
        });
    } catch (e) {
        showToast("Error loading equipment details", "error");
    }
}

async function deleteEquipment(eqId) {
    if (!confirm("Are you sure you want to delete this equipment? This action cannot be undone.")) return;
    try {
        const res = await fetchWithAuth(`${BASE_URL}/equipments/${eqId}`, {
            method: 'DELETE'
        });
        if (res.status === 204) {
            showToast("Equipment deleted successfully!");
            loadView('manageEquipments');
        } else {
            showToast("Failed to delete equipment. It might be in use.", "error");
        }
    } catch (e) {
        showToast("Server error", "error");
    }
}

async function renderManageDepartments(container) {
    try {
        const res = await fetchWithAuth(`${BASE_URL}/admin/departments`);
        const depts = await res.json();

        let html = `
            <div class="glass-panel" style="padding: 2rem;">
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;">
                    <h3 style="color: var(--accent-color);">Department List</h3>
                    <button class="btn btn-primary" onclick="openAddDeptModal()">+ Add New Department</button>
                </div>
                <div style="overflow-x: auto;">
                    <table style="width: 100%; border-collapse: collapse;">
                        <thead>
                            <tr style="border-bottom: 2px solid var(--glass-border); text-align: left;">
                                <th style="padding: 1rem;">ID</th>
                                <th style="padding: 1rem;">Name</th>
                                <th style="padding: 1rem;">Specializations</th>
                                <th style="padding: 1rem;">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
        `;

        depts.forEach(d => {
            html += `
                <tr style="border-bottom: 1px solid var(--glass-border);">
                    <td style="padding: 1rem;">#${d.deptId}</td>
                    <td style="padding: 1rem;"><strong>${d.deptName}</strong></td>
                    <td style="padding: 1rem;"><div style="max-width: 300px; font-size: 0.9rem; color: var(--text-secondary)">${d.specializations || 'None'}</div></td>
                    <td style="padding: 1rem;">
                        <div style="display: flex; gap: 0.5rem;">
                            <button class="btn btn-outline" style="padding: 0.3rem 0.6rem; font-size: 0.8rem;" onclick="openEditDeptModal(${d.deptId})">Edit</button>
                            <button class="btn btn-danger" style="padding: 0.3rem 0.6rem; font-size: 0.8rem;" onclick="deleteDept(${d.deptId})">Delete</button>
                        </div>
                    </td>
                </tr>
            `;
        });

        html += `</tbody></table></div></div>`;
        container.innerHTML = html;
    } catch (e) {
        container.innerHTML = `<p style="color:var(--danger)">Error loading departments.</p>`;
    }
}

async function openAddDeptModal() {
    const modalHtml = `
        <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Add New Department</h3>
        <form id="addDeptForm">
            <div class="form-group">
                <label class="form-label">Department Name</label>
                <input type="text" id="deptName" class="form-control">
            </div>
            <div class="form-group">
                <label class="form-label">Specializations (Comma separated)</label>
                <textarea id="deptSpecs" class="form-control" rows="3" placeholder="AI, Software Engineering, Data Science..."></textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Description</label>
                <textarea id="deptDesc" class="form-control" rows="2"></textarea>
            </div>
            <div style="margin-top: 2rem; display: flex; gap: 1rem;">
                <button type="submit" class="btn btn-primary w-full">Create</button>
                <button type="button" class="btn btn-outline w-full" onclick="closeModal()">Cancel</button>
            </div>
        </form>
    `;
    openModal(modalHtml);

    document.getElementById('addDeptForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = {
            deptName: document.getElementById('deptName').value,
            specializations: document.getElementById('deptSpecs').value,
            description: document.getElementById('deptDesc').value
        };

        const res = await fetchWithAuth(`${BASE_URL}/admin/departments`, {
            method: 'POST',
            body: JSON.stringify(data)
        });
        if (res.ok) {
            showToast("Department added", "success");
            closeModal();
            loadView('manageDepartments');
        }
    });
}

async function openEditDeptModal(id) {
    const res = await fetchWithAuth(`${BASE_URL}/admin/departments`);
    const depts = await res.json();
    const dept = depts.find(d => d.deptId === id);

    const modalHtml = `
        <h3 style="margin-bottom: 1.5rem; color: var(--accent-color);">Edit Department</h3>
        <form id="editDeptForm">
            <div class="form-group">
                <label class="form-label">Department Name</label>
                <input type="text" id="editDeptName" class="form-control" value="${dept.deptName}">
            </div>
            <div class="form-group">
                <label class="form-label">Specializations (Comma separated)</label>
                <textarea id="editDeptSpecs" class="form-control" rows="3">${dept.specializations || ''}</textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Description</label>
                <textarea id="editDeptDesc" class="form-control" rows="2">${dept.description || ''}</textarea>
            </div>
            <div style="margin-top: 2rem; display: flex; gap: 1rem;">
                <button type="submit" class="btn btn-primary w-full">Save</button>
                <button type="button" class="btn btn-outline w-full" onclick="closeModal()">Cancel</button>
            </div>
        </form>
    `;
    openModal(modalHtml);

    document.getElementById('editDeptForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = {
            deptName: document.getElementById('editDeptName').value,
            specializations: document.getElementById('editDeptSpecs').value,
            description: document.getElementById('editDeptDesc').value
        };

        const res = await fetchWithAuth(`${BASE_URL}/admin/departments/${id}`, {
            method: 'PUT',
            body: JSON.stringify(data)
        });
        if (res.ok) {
            showToast("Department updated", "success");
            closeModal();
            loadView('manageDepartments');
        }
    });
}

async function deleteDept(id) {
    if (!confirm("Are you sure? This may affect existing lecturers.")) return;
    const res = await fetchWithAuth(`${BASE_URL}/admin/departments/${id}`, { method: 'DELETE' });
    if (res.ok) {
        showToast("Department deleted", "success");
        loadView('manageDepartments');
    }
}

function updateSpecOptions(deptId) {
    const specSelect = document.getElementById('addSpecialization');
    if (!deptId || !window.currentDepts) {
        specSelect.innerHTML = '<option value="">-- Select Department First --</option>';
        return;
    }

    const dept = window.currentDepts.find(d => d.deptId == deptId);
    if (dept && dept.specializations) {
        const specs = dept.specializations.split(',').map(s => s.trim()).filter(s => s);
        specSelect.innerHTML = specs.map(s => `<option value="${s}">${s}</option>`).join('');
    } else {
        specSelect.innerHTML = '<option value="">No specializations found</option>';
    }
}

function updateEditSpecOptions(deptId, currentSpec = null) {
    const specSelect = document.getElementById('editSpecialization');
    if (!deptId || !window.editDepts) return;

    const dept = window.editDepts.find(d => d.deptId == deptId);
    if (dept && dept.specializations) {
        const specs = dept.specializations.split(',').map(s => s.trim()).filter(s => s);
        specSelect.innerHTML = specs.map(s => `<option value="${s}" ${s === currentSpec ? 'selected' : ''}>${s}</option>`).join('');
    } else {
        specSelect.innerHTML = '<option value="">No specializations found</option>';
    }
}
// --- Anime.js Background & Effects ---

function initBackground() {
    const canvas = document.getElementById('bg-canvas');
    const ctx = canvas.getContext('2d');
    let particles = [];

    function resize() {
        canvas.width = window.innerWidth;
        canvas.height = window.innerHeight;
    }

    window.addEventListener('resize', resize);
    resize();

    class Particle {
        constructor() {
            this.init();
        }

        init() {
            this.x = Math.random() * canvas.width;
            this.y = Math.random() * canvas.height;
            this.size = Math.random() * 2 + 1;
            this.speedX = Math.random() * 0.5 - 0.25;
            this.speedY = Math.random() * 0.5 - 0.25;
            this.opacity = Math.random() * 0.5 + 0.2;
        }

        update() {
            this.x += this.speedX;
            this.y += this.speedY;

            if (this.x < 0 || this.x > canvas.width) this.speedX *= -1;
            if (this.y < 0 || this.y > canvas.height) this.speedY *= -1;
        }

        draw() {
            ctx.fillStyle = `rgba(255, 255, 255, ${this.opacity})`;
            ctx.beginPath();
            ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2);
            ctx.fill();
        }
    }

    for (let i = 0; i < 100; i++) {
        particles.push(new Particle());
    }

    function animate() {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        
        // Draw grid connections
        ctx.strokeStyle = 'rgba(255, 255, 255, 0.05)';
        ctx.lineWidth = 0.5;
        
        particles.forEach((p, i) => {
            p.update();
            p.draw();
            
            for (let j = i + 1; j < particles.length; j++) {
                const p2 = particles[j];
                const dx = p.x - p2.x;
                const dy = p.y - p2.y;
                const dist = Math.sqrt(dx * dx + dy * dy);
                
                if (dist < 150) {
                    ctx.beginPath();
                    ctx.moveTo(p.x, p.y);
                    ctx.lineTo(p2.x, p2.y);
                    ctx.stroke();
                }
            }
        });

        requestAnimationFrame(animate);
    }

    animate();
}

// 3D Tilt Effect for Glass Panels
function applyTiltEffect() {
    document.addEventListener('mousemove', (e) => {
        const panels = document.querySelectorAll('.glass-panel');
        const xAxis = (window.innerWidth / 2 - e.pageX) / 50;
        const yAxis = (window.innerHeight / 2 - e.pageY) / 50;
        
        panels.forEach(panel => {
            if (panel.classList.contains('sidebar')) return; // Don't tilt sidebar
            panel.style.transform = `rotateY(${xAxis}deg) rotateX(${yAxis}deg)`;
        });
    });
}

// Initialize everything
document.addEventListener('DOMContentLoaded', () => {
    initBackground();
    applyTiltEffect();
    
    // Animate Navbar
    anime({
        targets: '.navbar',
        translateY: [-100, 0],
        opacity: [0, 1],
        duration: 1000,
        easing: 'easeOutExpo'
    });

    // Animate Sidebar items one by one
    anime({
        targets: '.nav-item',
        translateX: [-50, 0],
        opacity: [0, 1],
        delay: anime.stagger(100, {start: 500}),
        easing: 'easeOutExpo'
    });
});
