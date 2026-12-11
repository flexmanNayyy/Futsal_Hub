const API = "/api";

// ---- Simple session helpers (see TeamController note on the simplified auth model) ----
function getSession() {
  const raw = localStorage.getItem("futsalTeam");
  return raw ? JSON.parse(raw) : null;
}
function setSession(team) {
  localStorage.setItem("futsalTeam", JSON.stringify(team));
}
function clearSession() {
  localStorage.removeItem("futsalTeam");
}
function authHeaders() {
  const team = getSession();
  return team ? { "X-Team-Id": team.id } : {};
}

function formatDateTime(iso) {
  return new Date(iso).toLocaleString();
}

async function api(method, path, body) {
  const res = await fetch(API + path, {
    method,
    headers: { "Content-Type": "application/json", ...authHeaders() },
    body: body ? JSON.stringify(body) : undefined
  });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    const msg = (data && (data.error || data.fields)) ? (data.error || JSON.stringify(data.fields)) : "Request failed";
    throw new Error(msg);
  }
  return data;
}

// ---- View switching ----
function showDashboard(team) {
  document.getElementById("authView").classList.add("hidden");
  document.getElementById("dashboardView").classList.remove("hidden");
  document.getElementById("navTeamInfo").classList.remove("hidden");
  document.getElementById("navTeamName").textContent = team.name + " (ID " + team.id + ")" + (team.isAdmin ? " · Admin" : "");
  loadFields();
  loadOpenChallenges();
  loadMyBookings();
  document.getElementById("adminSection").classList.toggle("hidden", !team.isAdmin);
  if (team.isAdmin) loadAdminFields();
}
function showAuth() {
  document.getElementById("authView").classList.remove("hidden");
  document.getElementById("dashboardView").classList.add("hidden");
  document.getElementById("navTeamInfo").classList.add("hidden");
}
function logout() {
  clearSession();
  showAuth();
}

// ---- Auth ----
async function handleLogin(e) {
  e.preventDefault();
  const errorBox = document.getElementById("loginError");
  errorBox.classList.add("hidden");
  try {
    const team = await api("POST", "/teams/login", {
      email: document.getElementById("loginEmail").value,
      password: document.getElementById("loginPassword").value
    });
    setSession(team);
    showDashboard(team);
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.classList.remove("hidden");
  }
  return false;
}

async function handleRegister(e) {
  e.preventDefault();
  const errorBox = document.getElementById("registerError");
  errorBox.classList.add("hidden");
  try {
    const team = await api("POST", "/teams/register", {
      name: document.getElementById("regName").value,
      email: document.getElementById("regEmail").value,
      password: document.getElementById("regPassword").value,
      contactPhone: document.getElementById("regPhone").value
    });
    setSession(team);
    showDashboard(team);
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.classList.remove("hidden");
  }
  return false;
}

// ---- Fields ----
async function loadFields() {
  const fields = await api("GET", "/fields");
  const row = document.getElementById("fieldsRow");
  const select = document.getElementById("bookingField");
  const searchSelect = document.getElementById("searchField");

  row.innerHTML = "";
  select.innerHTML = "";
  if (searchSelect) searchSelect.innerHTML = '<option value="">Any field</option>';

  fields.forEach(f => {
    row.innerHTML += `
      <div class="col-md-3 col-sm-6">
        <div class="card field-card h-100">
          <div class="card-body pitch-stripe">
            <h6 class="card-title mb-1">${escapeHtml(f.name)}</h6>
            <p class="card-text small text-muted mb-1">${escapeHtml(f.location || "")}</p>
            <p class="card-text small">$${f.pricePerHour ?? "-"} / hr</p>
          </div>
        </div>
      </div>`;
    select.innerHTML += `<option value="${f.id}">${escapeHtml(f.name)} — ${escapeHtml(f.location || "")}</option>`;
    if (searchSelect) {
      searchSelect.innerHTML += `<option value="${f.id}">${escapeHtml(f.name)} — ${escapeHtml(f.location || "")}</option>`;
    }
  });
}
// ---- Booking search ----
async function runBookingSearch() {
  const params = new URLSearchParams();
  const fieldId = document.getElementById("searchField").value;
  const date = document.getElementById("searchDate").value;
  const status = document.getElementById("searchStatus").value;
  const type = document.getElementById("searchType").value;
  if (fieldId) params.set("fieldId", fieldId);
  if (date) params.set("date", date);
  if (status) params.set("status", status);
  if (type) params.set("type", type);

  const result = await api("GET", "/bookings/search?" + params.toString());
  const list = document.getElementById("searchResultsList");

  if (result.count === 0) {
    list.innerHTML = `<p class="text-muted">No bookings match those filters.</p>`;
    return;
  }

  list.innerHTML = result.results.map(b => `
    <div class="card mb-2">
      <div class="card-body py-2 d-flex justify-content-between align-items-center">
        <div>
          <strong>${escapeHtml(b.fieldName)}</strong> — ${formatRange(b.startTime, b.endTime)}
          <div class="small text-muted">${escapeHtml(b.hostTeamName)}${b.opponentTeamName ? " vs " + escapeHtml(b.opponentTeamName) : ""}</div>
        </div>
        <div>
          <span class="badge bg-secondary me-1">${b.type}</span>
          <span class="badge bg-dark">${b.status}</span>
        </div>
      </div>
    </div>`).join("");
}
async function loadFields() {
  const fields = await api("GET", "/fields");
  const row = document.getElementById("fieldsRow");
  const select = document.getElementById("bookingField");
  const searchSelect = document.getElementById("searchField");

  row.innerHTML = "";
  select.innerHTML = "";
  if (searchSelect) searchSelect.innerHTML = '<option value="">Any field</option>';

  fields.forEach(f => {
    row.innerHTML += `
      <div class="col-md-3 col-sm-6">
        <div class="card field-card h-100">
          <div class="card-body pitch-stripe">
            <h6 class="card-title mb-1">${escapeHtml(f.name)}</h6>
            <p class="card-text small text-muted mb-1">${escapeHtml(f.location || "")}</p>
            <p class="card-text small">$${f.pricePerHour ?? "-"} / hr</p>
          </div>
        </div>
      </div>`;
    select.innerHTML += `<option value="${f.id}">${escapeHtml(f.name)} — ${escapeHtml(f.location || "")}</option>`;
    if (searchSelect) {
      searchSelect.innerHTML += `<option value="${f.id}">${escapeHtml(f.name)} — ${escapeHtml(f.location || "")}</option>`;
    }
  });
}

// ---- Fields (admin management) ----
async function loadAdminFields() {
  const fields = await api("GET", "/fields");
  const body = document.getElementById("adminFieldsTableBody");
  body.innerHTML = fields.map(f => `
    <tr>
      <td>${escapeHtml(f.name)}</td>
      <td>${escapeHtml(f.location || "")}</td>
      <td>$${f.pricePerHour ?? "-"}</td>
      <td class="text-end">
        <button class="btn btn-sm btn-outline-turf me-1" onclick='openFieldModal(${JSON.stringify(f)})'>Edit</button>
        <button class="btn btn-sm btn-outline-danger" onclick="deleteField(${f.id})">Delete</button>
      </td>
    </tr>`).join("");
}

function openFieldModal(field) {
  document.getElementById("fieldFormError").classList.add("hidden");
  document.getElementById("fieldForm").reset();
  document.getElementById("fieldModalTitle").textContent = field ? "Edit field" : "Add field";
  document.getElementById("fieldId").value = field ? field.id : "";
  document.getElementById("fieldName").value = field ? field.name : "";
  document.getElementById("fieldLocation").value = field ? (field.location || "") : "";
  document.getElementById("fieldPrice").value = field ? field.pricePerHour : "";
  new bootstrap.Modal(document.getElementById("fieldModal")).show();
}

async function handleSaveField(e) {
  e.preventDefault();
  const errorBox = document.getElementById("fieldFormError");
  errorBox.classList.add("hidden");
  const id = document.getElementById("fieldId").value;
  const payload = {
    name: document.getElementById("fieldName").value,
    location: document.getElementById("fieldLocation").value,
    pricePerHour: Number(document.getElementById("fieldPrice").value)
  };
  try {
    if (id) {
      await api("PUT", `/fields/${id}`, payload);
    } else {
      await api("POST", "/fields", payload);
    }
    bootstrap.Modal.getInstance(document.getElementById("fieldModal")).hide();
    loadFields();
    loadAdminFields();
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.classList.remove("hidden");
  }
  return false;
}

async function deleteField(fieldId) {
  if (!confirm("Delete this field? This can't be undone.")) return;
  try {
    await api("DELETE", `/fields/${fieldId}`);
    loadFields();
    loadAdminFields();
  } catch (err) {
    alert(err.message);
  }
}

// ---- Open challenges ----
async function loadOpenChallenges() {
  const list = await api("GET", "/bookings/open-challenges");
  const container = document.getElementById("openChallengesList");
  const team = getSession();
  if (list.length === 0) {
    container.innerHTML = `<p class="text-muted">No open challenges right now — be the first to post one.</p>`;
    return;
  }
  container.innerHTML = list.map(b => {
    const isMine = team && b.hostTeamId === team.id;
    return `
      <div class="card mb-2">
        <div class="card-body d-flex justify-content-between align-items-center flex-wrap gap-2">
          <div>
            <span class="badge badge-open">OPEN</span>
            <strong class="ms-2">${escapeHtml(b.fieldName)}</strong>
            — hosted by <strong>${escapeHtml(b.hostTeamName)}</strong>
            <div class="small text-muted">${formatRange(b.startTime, b.endTime)} · ${b.pendingRequestCount} pending request(s)</div>
          </div>
          <div>
            ${isMine
              ? `<button class="btn btn-sm btn-turf" onclick="openRequestsModal(${b.id})">View requests</button>`
              : `<button class="btn btn-sm btn-outline-turf" onclick="sendRequest(${b.id})">Request to play</button>`}
          </div>
        </div>
      </div>`;
  }).join("");
}

async function sendRequest(bookingId) {
  try {
    await api("POST", `/bookings/${bookingId}/requests`);
    alert("Request sent — the host team will review it.");
    loadOpenChallenges();
    loadMyBookings();
  } catch (err) {
    alert(err.message);
  }
}

// ---- My bookings ----
async function loadMyBookings() {
  const list = await api("GET", "/bookings/mine");
  const container = document.getElementById("myBookingsList");
  const team = getSession();
  if (list.length === 0) {
    container.innerHTML = `<p class="text-muted">You haven't booked or joined any matches yet.</p>`;
    return;
  }
  container.innerHTML = list.map(b => {
    const statusBadge = b.status === "CONFIRMED" ? "badge-confirmed"
      : b.status === "CANCELLED" ? "badge-cancelled" : "badge-open";
    const typeBadge = b.type === "PRIVATE" ? "badge-private" : "badge-open";
    const isHost = team && b.hostTeamId === team.id;
    const opponentLine = b.opponentTeamName ? `vs <strong>${escapeHtml(b.opponentTeamName)}</strong>` : "(no opponent yet)";
    let actions = "";
    if (isHost && b.status === "PENDING" && b.type === "OPEN_CHALLENGE") {
      actions += `<button class="btn btn-sm btn-turf me-1" onclick="openRequestsModal(${b.id})">View requests (${b.pendingRequestCount})</button>`;
    }
    if (isHost && b.status !== "CANCELLED") {
      actions += `<button class="btn btn-sm btn-outline-danger" onclick="cancelBooking(${b.id})">Cancel</button>`;
    }
    return `
      <div class="card mb-2">
        <div class="card-body d-flex justify-content-between align-items-center flex-wrap gap-2">
          <div>
            <span class="badge ${statusBadge}">${b.status}</span>
            <span class="badge ${typeBadge}">${b.type === "PRIVATE" ? "PRIVATE" : "OPEN"}</span>
            <strong class="ms-2">${escapeHtml(b.fieldName)}</strong>
            — ${escapeHtml(b.hostTeamName)} ${opponentLine}
            <div class="small text-muted">${formatRange(b.startTime, b.endTime)}</div>
          </div>
          <div>${actions}</div>
        </div>
      </div>`;
  }).join("");
}

async function cancelBooking(bookingId) {
  if (!confirm("Cancel this booking? This frees up the field slot.")) return;
  try {
    await api("DELETE", `/bookings/${bookingId}`);
    loadOpenChallenges();
    loadMyBookings();
  } catch (err) {
    alert(err.message);
  }
}

// ---- Create booking modal ----
function toggleOpponentField() {
  const isPrivate = document.getElementById("modePrivate").checked;
  document.getElementById("opponentFieldWrap").classList.toggle("hidden", !isPrivate);
}

async function handleCreateBooking(e) {
  e.preventDefault();
  const errorBox = document.getElementById("createBookingError");
  errorBox.classList.add("hidden");
  const fieldId = Number(document.getElementById("bookingField").value);
  const startTime = document.getElementById("bookingStart").value;
  const endTime = document.getElementById("bookingEnd").value;
  const isPrivate = document.getElementById("modePrivate").checked;

  try {
    if (isPrivate) {
      const opponentTeamId = Number(document.getElementById("bookingOpponentId").value);
      if (!opponentTeamId) throw new Error("Enter the opponent team's ID for a private booking");
      await api("POST", "/bookings/private", { fieldId, startTime, endTime, opponentTeamId });
    } else {
      await api("POST", "/bookings", { fieldId, startTime, endTime, type: "OPEN_CHALLENGE" });
    }
    bootstrap.Modal.getInstance(document.getElementById("createBookingModal")).hide();
    document.getElementById("createBookingForm").reset();
    loadOpenChallenges();
    loadMyBookings();
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.classList.remove("hidden");
  }
  return false;
}

// ---- Requests modal ----
let currentRequestsBookingId = null;

async function openRequestsModal(bookingId) {
  currentRequestsBookingId = bookingId;
  await refreshRequestsModal();
  new bootstrap.Modal(document.getElementById("requestsModal")).show();
}

async function refreshRequestsModal() {
  const requests = await api("GET", `/bookings/${currentRequestsBookingId}/requests`);
  const container = document.getElementById("requestsList");
  if (requests.length === 0) {
    container.innerHTML = `<p class="text-muted">No requests yet.</p>`;
    return;
  }
  container.innerHTML = requests.map(r => {
    const badge = r.status === "ACCEPTED" ? "badge-confirmed" : r.status === "DECLINED" ? "badge-cancelled" : "badge-open";
    const actions = r.status === "PENDING"
      ? `<button class="btn btn-sm btn-turf me-1" onclick="acceptRequest(${r.id})">Accept</button>
         <button class="btn btn-sm btn-outline-danger" onclick="declineRequest(${r.id})">Decline</button>`
      : "";
    return `
      <div class="d-flex justify-content-between align-items-center border-bottom py-2">
        <div><strong>${escapeHtml(r.requestingTeamName)}</strong> <span class="badge ${badge} ms-1">${r.status}</span></div>
        <div>${actions}</div>
      </div>`;
  }).join("");
}

async function acceptRequest(requestId) {
  try {
    await api("PUT", `/bookings/${currentRequestsBookingId}/requests/${requestId}/accept`);
    await refreshRequestsModal();
    loadOpenChallenges();
    loadMyBookings();
  } catch (err) {
    alert(err.message);
  }
}

async function declineRequest(requestId) {
  try {
    await api("PUT", `/bookings/${currentRequestsBookingId}/requests/${requestId}/decline`);
    await refreshRequestsModal();
    loadOpenChallenges();
    loadMyBookings();
  } catch (err) {
    alert(err.message);
  }
}

// ---- Utilities ----
function formatRange(start, end) {
  const s = new Date(start), e = new Date(end);
  const opts = { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" };
  return s.toLocaleString(undefined, opts) + " – " + e.toLocaleString(undefined, { hour: "2-digit", minute: "2-digit" });
}
function escapeHtml(str) {
  if (str === null || str === undefined) return "";
  return String(str).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

// ---- Boot ----
(function init() {
  const team = getSession();
  if (team) showDashboard(team);
  else showAuth();
})();
