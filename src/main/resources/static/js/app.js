/* ══════════════════════════════════════════════════════
   LibraNet — Frontend Application Logic
   ══════════════════════════════════════════════════════ */

'use strict';

// ── State ──────────────────────────────────────────────
const state = {
  user: null,           // { username, role }
  booksPage: 0,
  booksTotal: 0,
  booksTotalPages: 0,
  allBorrows: [],
  borrowFilter: 'all',
};

// ── API ────────────────────────────────────────────────
const api = {
  async req(method, url, body) {
    const opts = {
      method,
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
    };
    if (body) opts.body = JSON.stringify(body);
    const res = await fetch(url, opts);
    const data = await res.json().catch(() => ({}));
    return { ok: res.ok, status: res.status, data };
  },
  get:    (url)       => api.req('GET',    url),
  post:   (url, body) => api.req('POST',   url, body),
  put:    (url, body) => api.req('PUT',    url, body),
  delete: (url)       => api.req('DELETE', url),

  // Form-encoded login (Spring Security form login)
  async login(username, password) {
    const body = new URLSearchParams({ username, password });
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body,
    });
    const data = await res.json().catch(() => ({}));
    return { ok: res.ok, data };
  },
};

// ── Utility ────────────────────────────────────────────
function debounce(fn, ms) {
  let t;
  return (...args) => { clearTimeout(t); t = setTimeout(() => fn(...args), ms); };
}

function toast(msg, type = 'info') {
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  const icon = type === 'success' ? '✅' : type === 'error' ? '❌' : 'ℹ️';
  el.innerHTML = `<span>${icon}</span><span>${msg}</span>`;
  document.getElementById('toast-container').appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

function setVisible(selector, visible) {
  document.querySelectorAll(selector).forEach(el => {
    visible ? el.classList.remove('hidden') : el.classList.add('hidden');
  });
}

function showError(id, msg) {
  const el = document.getElementById(id);
  el.textContent = msg;
  el.classList.remove('hidden');
}
function hideError(id) { document.getElementById(id)?.classList.add('hidden'); }

function fmtDate(d) {
  if (!d) return '—';
  return new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

function statusBadge(status) {
  return `<span class="status-badge status-${status}">${status}</span>`;
}

// ═══════════════════════════════════════════════════════
// BOOT — Check session on load
// ═══════════════════════════════════════════════════════
window.addEventListener('DOMContentLoaded', async () => {
  const r = await api.get('/api/auth/me');
  if (r.ok && r.data.data) {
    bootApp(r.data.data);
  } else {
    showPage('login-page');
  }
});

function bootApp(user) {
  state.user = user;
  document.getElementById('user-name').textContent = user.username;
  document.getElementById('user-role').textContent = user.role;
  document.getElementById('user-avatar').textContent = user.username[0].toUpperCase();

  const isStaff = user.role === 'ADMIN' || user.role === 'LIBRARIAN';
  const isMember = user.role === 'MEMBER';

  setVisible('.staff-only', isStaff);
  setVisible('.member-only', isMember);

  showPage('main-app');
  navigate(isStaff ? 'dashboard' : 'books');
}

// ═══════════════════════════════════════════════════════
// PAGE / NAVIGATION
// ═══════════════════════════════════════════════════════
function showPage(id) {
  document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
  document.getElementById(id).classList.add('active');
}

function navigate(page) {
  // Update nav active state
  document.querySelectorAll('.nav-item').forEach(item => {
    item.classList.toggle('active', item.dataset.page === page);
  });

  // Update title
  const titles = {
    dashboard:  'Dashboard',
    books:      'Books',
    members:    'Members',
    borrows:    'Borrow Records',
    'my-borrows': 'My Borrows',
  };
  document.getElementById('page-title').textContent = titles[page] || page;

  // Hide all views, show target
  document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
  const view = document.getElementById(`view-${page}`);
  if (view) view.classList.add('active');

  // Load data
  if (page === 'dashboard') loadDashboard();
  if (page === 'books')     loadBooks();
  if (page === 'members')   loadMembers();
  if (page === 'borrows')   loadBorrows();
  if (page === 'my-borrows') loadMyBorrows();

  return false;
}

function toggleSidebar() {
  document.getElementById('sidebar').classList.toggle('open');
}

// ═══════════════════════════════════════════════════════
// LOGIN
// ═══════════════════════════════════════════════════════
document.getElementById('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  hideError('login-error');

  const btn = document.getElementById('login-btn');
  btn.querySelector('.btn-text').classList.add('hidden');
  btn.querySelector('.spinner').classList.remove('hidden');
  btn.disabled = true;

  const username = document.getElementById('username').value.trim();
  const password = document.getElementById('password').value;

  const r = await api.login(username, password);

  btn.querySelector('.btn-text').classList.remove('hidden');
  btn.querySelector('.spinner').classList.add('hidden');
  btn.disabled = false;

  if (r.ok && r.data.data) {
    bootApp(r.data.data);
  } else {
    showError('login-error', r.data.message || 'Login failed');
  }
});

function togglePw() {
  const input = document.getElementById('password');
  input.type = input.type === 'password' ? 'text' : 'password';
}

// ═══════════════════════════════════════════════════════
// LOGOUT
// ═══════════════════════════════════════════════════════
async function logout() {
  await api.post('/api/auth/logout');
  state.user = null;
  showPage('login-page');
  document.getElementById('username').value = '';
  document.getElementById('password').value = '';
}

// ═══════════════════════════════════════════════════════
// DASHBOARD
// ═══════════════════════════════════════════════════════
async function loadDashboard() {
  // Load stats
  const r = await api.get('/api/dashboard/stats');
  if (r.ok) {
    const s = r.data.data;
    const grid = document.getElementById('stats-grid');
    grid.innerHTML = `
      <div class="stat-card glass stat-primary">
        <span class="stat-icon">📚</span>
        <span class="stat-value">${s.totalBooks}</span>
        <span class="stat-label">Total Books</span>
      </div>
      <div class="stat-card glass stat-success">
        <span class="stat-icon">✅</span>
        <span class="stat-value">${s.availableBooks}</span>
        <span class="stat-label">Available</span>
      </div>
      <div class="stat-card glass stat-primary">
        <span class="stat-icon">👥</span>
        <span class="stat-value">${s.totalMembers}</span>
        <span class="stat-label">Members</span>
      </div>
      <div class="stat-card glass stat-warning">
        <span class="stat-icon">🔄</span>
        <span class="stat-value">${s.activeBorrows}</span>
        <span class="stat-label">Active Borrows</span>
      </div>
      <div class="stat-card glass stat-danger">
        <span class="stat-icon">⚠️</span>
        <span class="stat-value">${s.overdueBooks}</span>
        <span class="stat-label">Overdue</span>
      </div>
      <div class="stat-card glass stat-success">
        <span class="stat-icon">↩️</span>
        <span class="stat-value">${s.returnedToday}</span>
        <span class="stat-label">Returned Today</span>
      </div>
    `;

    // Show overdue badge in header
    const badge = document.getElementById('overdue-badge');
    if (s.overdueBooks > 0) {
      badge.textContent = `⚠️ ${s.overdueBooks} overdue`;
      badge.style.display = 'inline-flex';
    } else {
      badge.style.display = 'none';
    }
  }

  // Load recent activity
  const r2 = await api.get('/api/dashboard/recent?limit=8');
  if (r2.ok) {
    const list = document.getElementById('recent-activity');
    const records = r2.data.data;
    if (!records.length) {
      list.innerHTML = '<p class="text-muted text-sm">No borrow records yet.</p>';
      return;
    }
    list.innerHTML = records.map(b => `
      <div class="activity-item">
        <div class="activity-dot ${b.status.toLowerCase()}"></div>
        <div class="activity-info">
          <div class="activity-book" title="${b.bookTitle}">${b.bookTitle}</div>
          <div class="activity-meta">${b.memberName} · Due ${fmtDate(b.dueDate)}</div>
        </div>
        ${statusBadge(b.status)}
      </div>
    `).join('');
  }
}

async function quickIssue() {
  const memberId  = parseInt(document.getElementById('qi-member').value);
  const bookId    = parseInt(document.getElementById('qi-book').value);
  const borrowDays = parseInt(document.getElementById('qi-days').value) || 14;
  const msg = document.getElementById('qi-msg');

  if (!memberId || !bookId) { msg.innerHTML = `<div class="alert alert-error">Enter valid IDs.</div>`; return; }

  const r = await api.post('/api/borrows/issue', { memberId, bookId, borrowDays });
  if (r.ok) {
    msg.innerHTML = `<div class="alert alert-success">Issued! Due: ${fmtDate(r.data.data.dueDate)}</div>`;
    loadDashboard();
  } else {
    msg.innerHTML = `<div class="alert alert-error">${r.data.message}</div>`;
  }
}

// ═══════════════════════════════════════════════════════
// BOOKS
// ═══════════════════════════════════════════════════════
const debouncedLoadBooks = debounce(loadBooks, 400);

async function loadBooks(page = state.booksPage) {
  state.booksPage = page;
  const keyword = document.getElementById('book-search')?.value?.trim() || '';
  const url = `/api/books?page=${page}&size=10&sort=title${keyword ? '&keyword=' + encodeURIComponent(keyword) : ''}`;
  const r = await api.get(url);
  if (!r.ok) return;

  const pageData = r.data.data;
  state.booksTotal = pageData.totalElements;
  state.booksTotalPages = pageData.totalPages;

  const isStaff = state.user?.role === 'ADMIN' || state.user?.role === 'LIBRARIAN';
  const isAdmin = state.user?.role === 'ADMIN';

  const tbody = document.getElementById('books-tbody');
  if (!pageData.content.length) {
    tbody.innerHTML = `<tr><td colspan="7" class="text-muted text-sm" style="text-align:center;padding:2rem">No books found.</td></tr>`;
    document.getElementById('books-pagination').innerHTML = '';
    return;
  }

  tbody.innerHTML = pageData.content.map(b => {
    const avClass = b.availableCopies === 0 ? 'available-none' : b.availableCopies <= 2 ? 'available-low' : 'available-ok';
    return `<tr>
      <td><span style="font-family:monospace;color:var(--text-muted)">#${b.id}</span></td>
      <td><strong>${esc(b.title)}</strong>${b.isbn ? `<br><small class="text-muted" style="font-family:monospace">${esc(b.isbn)}</small>` : ''}</td>
      <td>${esc(b.author)}</td>
      <td>${b.genre ? `<span class="status-badge status-MEMBER">${esc(b.genre)}</span>` : '—'}</td>
      <td><span class="available-count ${avClass}">${b.availableCopies}</span></td>
      <td>${b.totalCopies}</td>
      <td class="actions staff-only ${isStaff ? '' : 'hidden'}">
        <button class="btn btn-ghost btn-sm" onclick="openBookModal(${JSON.stringify(b).replace(/"/g,'&quot;')})">✏️</button>
        ${isAdmin ? `<button class="btn btn-danger btn-sm" onclick="deleteBook(${b.id},'${esc(b.title)}')">🗑</button>` : ''}
      </td>
    </tr>`;
  }).join('');

  // Set staff-only column visibility in table
  document.querySelectorAll('.staff-only').forEach(el => {
    isStaff ? el.classList.remove('hidden') : el.classList.add('hidden');
  });

  renderPagination(pageData.totalPages, page);
}

function renderPagination(totalPages, current) {
  const wrap = document.getElementById('books-pagination');
  if (totalPages <= 1) { wrap.innerHTML = ''; return; }
  let html = '';
  for (let i = 0; i < totalPages; i++) {
    html += `<button class="page-btn ${i === current ? 'active' : ''}" onclick="loadBooks(${i})">${i+1}</button>`;
  }
  wrap.innerHTML = html;
}

function esc(str) {
  if (!str) return '';
  return String(str).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}

// ── Book Modal ─────────────────────────────────────────
function openBookModal(book) {
  document.getElementById('book-modal-title').textContent = book ? 'Edit Book' : 'Add Book';
  document.getElementById('book-id').value       = book?.id || '';
  document.getElementById('book-title').value    = book?.title || '';
  document.getElementById('book-author').value   = book?.author || '';
  document.getElementById('book-isbn').value     = book?.isbn || '';
  document.getElementById('book-genre').value    = book?.genre || '';
  document.getElementById('book-publisher').value = book?.publisher || '';
  document.getElementById('book-year').value     = book?.publishYear || '';
  document.getElementById('book-copies').value   = book?.totalCopies || 1;
  document.getElementById('book-desc').value     = book?.description || '';
  hideError('book-form-error');
  document.getElementById('book-modal').classList.remove('hidden');
}

async function submitBook(e) {
  e.preventDefault();
  hideError('book-form-error');
  const id = document.getElementById('book-id').value;
  const body = {
    title:       document.getElementById('book-title').value,
    author:      document.getElementById('book-author').value,
    isbn:        document.getElementById('book-isbn').value,
    genre:       document.getElementById('book-genre').value,
    publisher:   document.getElementById('book-publisher').value,
    publishYear: document.getElementById('book-year').value ? parseInt(document.getElementById('book-year').value) : null,
    totalCopies: parseInt(document.getElementById('book-copies').value),
    description: document.getElementById('book-desc').value,
  };

  const r = id
    ? await api.put(`/api/books/${id}`, body)
    : await api.post('/api/books', body);

  if (r.ok) {
    closeModal('book-modal');
    toast(id ? 'Book updated!' : 'Book added!', 'success');
    loadBooks();
  } else {
    const msg = r.data.message || 'Operation failed';
    showError('book-form-error', msg);
  }
}

async function deleteBook(id, title) {
  if (!confirm(`Delete "${title}"? This cannot be undone.`)) return;
  const r = await api.delete(`/api/books/${id}`);
  if (r.ok) { toast('Book deleted.', 'success'); loadBooks(); }
  else toast(r.data.message || 'Delete failed', 'error');
}

// ═══════════════════════════════════════════════════════
// MEMBERS
// ═══════════════════════════════════════════════════════
async function loadMembers() {
  const r = await api.get('/api/members');
  if (!r.ok) { toast('Failed to load members', 'error'); return; }

  const tbody = document.getElementById('members-tbody');
  const members = r.data.data;
  if (!members.length) {
    tbody.innerHTML = `<tr><td colspan="7" class="text-muted text-sm" style="text-align:center;padding:2rem">No members.</td></tr>`;
    return;
  }

  tbody.innerHTML = members.map(m => `
    <tr>
      <td><span style="font-family:monospace;color:var(--text-muted)">#${m.id}</span></td>
      <td><strong>${esc(m.username)}</strong></td>
      <td>${esc(m.fullName)}</td>
      <td>${esc(m.email)}</td>
      <td><span class="status-badge status-${m.role}">${m.role}</span></td>
      <td><span class="status-badge ${m.active ? 'status-active' : 'status-inactive'}">${m.active ? 'Active' : 'Inactive'}</span></td>
      <td class="actions">
        <button class="btn btn-ghost btn-sm" onclick="openMemberModal(${JSON.stringify(m).replace(/"/g,'&quot;')})">✏️</button>
        <button class="btn btn-sm ${m.active ? 'btn-danger' : 'btn-success'}" onclick="toggleMember(${m.id})">
          ${m.active ? '🔒' : '🔓'}
        </button>
        <button class="btn btn-danger btn-sm" onclick="deleteMember(${m.id},'${esc(m.username)}')">🗑</button>
      </td>
    </tr>
  `).join('');
}

function openMemberModal(member) {
  document.getElementById('member-modal-title').textContent = member ? 'Edit Member' : 'New Member';
  document.getElementById('member-id').value   = member?.id || '';
  document.getElementById('m-username').value  = member?.username || '';
  document.getElementById('m-fullname').value  = member?.fullName || '';
  document.getElementById('m-email').value     = member?.email || '';
  document.getElementById('m-password').value  = '';
  document.getElementById('m-phone').value     = member?.phone || '';
  document.getElementById('m-role').value      = member?.role || 'MEMBER';
  hideError('member-form-error');
  document.getElementById('member-modal').classList.remove('hidden');
}

async function submitMember(e) {
  e.preventDefault();
  hideError('member-form-error');
  const id = document.getElementById('member-id').value;
  const password = document.getElementById('m-password').value;
  const body = {
    username: document.getElementById('m-username').value,
    fullName: document.getElementById('m-fullname').value,
    email:    document.getElementById('m-email').value,
    phone:    document.getElementById('m-phone').value,
    role:     document.getElementById('m-role').value,
  };
  if (password) body.password = password;
  if (!id && !password) { showError('member-form-error', 'Password required for new member'); return; }

  const r = id
    ? await api.put(`/api/members/${id}`, body)
    : await api.post('/api/members', body);

  if (r.ok) {
    closeModal('member-modal');
    toast(id ? 'Member updated!' : 'Member created!', 'success');
    loadMembers();
  } else {
    showError('member-form-error', r.data.message || 'Operation failed');
  }
}

async function toggleMember(id) {
  const r = await api.put(`/api/members/${id}/toggle`);
  if (r.ok) { toast(r.data.message, 'success'); loadMembers(); }
  else toast('Failed to toggle member', 'error');
}

async function deleteMember(id, username) {
  if (!confirm(`Delete member "${username}"? This cannot be undone.`)) return;
  const r = await api.delete(`/api/members/${id}`);
  if (r.ok) { toast('Member deleted.', 'success'); loadMembers(); }
  else toast(r.data.message || 'Delete failed', 'error');
}

// ═══════════════════════════════════════════════════════
// BORROWS
// ═══════════════════════════════════════════════════════
async function loadBorrows() {
  const r = await api.get('/api/borrows');
  if (!r.ok) { toast('Failed to load borrows', 'error'); return; }
  state.allBorrows = r.data.data;
  renderBorrows();
}

function filterBorrows(filter, btn) {
  state.borrowFilter = filter;
  document.querySelectorAll('.filter-tab').forEach(t => t.classList.remove('active'));
  btn.classList.add('active');
  renderBorrows();
}

function renderBorrows() {
  const tbody = document.getElementById('borrows-tbody');
  let records = state.allBorrows;
  if (state.borrowFilter !== 'all') {
    records = records.filter(b => b.status === state.borrowFilter);
  }
  if (!records.length) {
    tbody.innerHTML = `<tr><td colspan="7" class="text-muted text-sm" style="text-align:center;padding:2rem">No records found.</td></tr>`;
    return;
  }

  const isAdmin = state.user?.role === 'ADMIN';
  tbody.innerHTML = records.map(b => `
    <tr>
      <td><span style="font-family:monospace;color:var(--text-muted)">#${b.id}</span></td>
      <td><strong>${esc(b.bookTitle)}</strong><br><small class="text-muted">#${b.bookId}</small></td>
      <td>${esc(b.memberName)}<br><small class="text-muted">@${esc(b.memberUsername)}</small></td>
      <td>${fmtDate(b.issueDate)}</td>
      <td style="color:${b.status==='OVERDUE'?'var(--danger)':''}">${fmtDate(b.dueDate)}</td>
      <td>${statusBadge(b.status)}</td>
      <td class="actions">
        ${b.status !== 'RETURNED'
          ? `<button class="btn btn-success btn-sm" onclick="returnBook(${b.id})">↩ Return</button>`
          : `<span class="text-muted text-sm">${fmtDate(b.returnDate)}</span>`
        }
      </td>
    </tr>
  `).join('');
}

async function returnBook(id) {
  if (!confirm('Mark this book as returned?')) return;
  const r = await api.put(`/api/borrows/return/${id}`);
  if (r.ok) { toast('Book returned successfully!', 'success'); loadBorrows(); }
  else toast(r.data.message || 'Return failed', 'error');
}

// ═══════════════════════════════════════════════════════
// MY BORROWS (Member view)
// ═══════════════════════════════════════════════════════
async function loadMyBorrows() {
  const r = await api.get('/api/borrows/my');
  if (!r.ok) { toast('Failed to load your borrows', 'error'); return; }

  const tbody = document.getElementById('my-borrows-tbody');
  const records = r.data.data;

  if (!records.length) {
    tbody.innerHTML = `<tr><td colspan="6" class="text-muted text-sm" style="text-align:center;padding:2rem">You have no borrow history yet.</td></tr>`;
    return;
  }

  tbody.innerHTML = records.map(b => `
    <tr>
      <td><strong>${esc(b.bookTitle)}</strong></td>
      <td>${esc(b.bookAuthor)}</td>
      <td>${fmtDate(b.issueDate)}</td>
      <td style="color:${b.status==='OVERDUE'?'var(--danger)':''}">${fmtDate(b.dueDate)}</td>
      <td>${b.returnDate ? fmtDate(b.returnDate) : '—'}</td>
      <td>${statusBadge(b.status)}</td>
    </tr>
  `).join('');
}

// ═══════════════════════════════════════════════════════
// MODALS
// ═══════════════════════════════════════════════════════
function closeModal(id) {
  document.getElementById(id).classList.add('hidden');
}

// Close modal on overlay click
document.querySelectorAll('.modal-overlay').forEach(overlay => {
  overlay.addEventListener('click', (e) => {
    if (e.target === overlay) overlay.classList.add('hidden');
  });
});

// ESC to close modals
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') {
    document.querySelectorAll('.modal-overlay:not(.hidden)').forEach(m => m.classList.add('hidden'));
  }
});
