let authHeader = null;
let currentUser = null;
let cachedProducts = [];
let abcChartInstance = null;

// LOGIN & SESSION
document.getElementById("login-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const user = document.getElementById("username").value.trim();
    const pass = document.getElementById("password").value;
    await authenticate(user, pass);
});

async function quickLogin(user, pass) {
    document.getElementById("username").value = user;
    document.getElementById("password").value = pass;
    await authenticate(user, pass);
}

async function authenticate(username, password) {
    const token = "Basic " + btoa(username + ":" + password);
    const errorBox = document.getElementById("login-error");
    errorBox.classList.add("hidden");

    try {
        const res = await fetch("/api/auth/me", {
            headers: { "Authorization": token }
        });

        if (!res.ok) {
            errorBox.textContent = "Invalid username or password.";
            errorBox.classList.remove("hidden");
            return;
        }

        currentUser = await res.json();
        authHeader = token;

        document.getElementById("login-screen").classList.add("hidden");
        document.getElementById("app-shell").classList.remove("hidden");

        configureRoleWorkspace(currentUser);
        await refreshAllData();
    } catch (err) {
        errorBox.textContent = "Cannot reach server. Make sure Spring Boot is running.";
        errorBox.classList.remove("hidden");
    }
}

function logout() {
    authHeader = null;
    currentUser = null;
    document.getElementById("app-shell").classList.add("hidden");
    document.getElementById("login-screen").classList.remove("hidden");
}

// ROLE-SPECIFIC DASHBOARD & NAVIGATION SETUP
function configureRoleWorkspace(user) {
    const role = user.role;
    const initials = (user.fullName || user.username)
        .split(" ")
        .map(part => part[0])
        .join("")
        .substring(0, 2)
        .toUpperCase();

    // Sidebar user card
    document.getElementById("user-avatar").textContent = initials;
    document.getElementById("current-user").textContent = user.fullName || user.username;
    document.getElementById("current-emp-code").textContent = `${user.employeeCode || "EMP"} • ${user.department || ""}`;
    document.getElementById("current-role").textContent = role;

    // Populate Employee Profile Tab
    document.getElementById("profile-large-avatar").textContent = initials;
    document.getElementById("prof-full-name").textContent = user.fullName || user.username;
    document.getElementById("prof-job-title").textContent = user.jobTitle || role;
    document.getElementById("prof-role-badge").textContent = role;
    document.getElementById("prof-emp-code").textContent = user.employeeCode || "-";
    document.getElementById("prof-username").textContent = user.username;
    document.getElementById("prof-department").textContent = user.department || "-";
    document.getElementById("prof-zone").textContent = user.warehouseZone || "-";
    document.getElementById("prof-shift").textContent = user.shiftTiming || "-";
    document.getElementById("prof-joined").textContent = user.createdAt ? user.createdAt.split("T")[0] : "Active";
    document.getElementById("prof-email-input").value = user.email || "";
    document.getElementById("prof-phone-input").value = user.phone || "";

    // Reset visibility first
    const navOverview = document.getElementById("nav-overview");
    const navWarehouse = document.getElementById("nav-warehouse");
    const navProducts = document.getElementById("nav-products");
    const navAudit = document.getElementById("nav-audit");
    const navCatalog = document.getElementById("nav-catalog");

    [navOverview, navWarehouse, navProducts, navAudit, navCatalog].forEach(el => el.classList.remove("hidden"));
    document.querySelectorAll(".admin-analyst-only").forEach(el => el.classList.remove("hidden"));
    document.getElementById("admin-directory-card").classList.add("hidden");

    const roleBanner = document.getElementById("role-banner");

    if (role === "WAREHOUSE_STAFF") {
        document.getElementById("workspace-label").textContent = "Warehouse Floor Portal";
        navAudit.classList.add("hidden");
        navCatalog.classList.add("hidden");
        // Hide financial margins from floor staff
        document.querySelectorAll(".admin-analyst-only").forEach(el => el.classList.add("hidden"));

        roleBanner.innerHTML = `
            <div>
                <strong>Warehouse Floor Operations (${user.warehouseZone || "Main Bay"})</strong>
                <p>Receive incoming supplier shipments or dispatch customer orders using automated FEFO expiry sorting.</p>
            </div>
            <div style="display:flex; gap:8px;">
                <button class="btn btn-primary" onclick="switchTab('warehouse')">Open Receive & FEFO Dispatch</button>
                <button class="btn btn-outline" onclick="switchTab('products')">Check Shelf Stock</button>
            </div>
        `;
        switchTab("warehouse");
    } else if (role === "INVENTORY_ANALYST") {
        document.getElementById("workspace-label").textContent = "Analyst Control Center";
        navWarehouse.classList.add("hidden");
        navCatalog.classList.add("hidden");

        roleBanner.innerHTML = `
            <div>
                <strong>Loss-Prevention & ABC Analytics Workspace</strong>
                <p>Monitor near-expiry risk, audit physical vs. system stock variances, and recalculate Pareto ABC classes.</p>
            </div>
            <div style="display:flex; gap:8px;">
                <button class="btn btn-primary" onclick="switchTab('audit')">Run Shrinkage Audit</button>
                <button class="btn btn-outline" onclick="recalculateAbc()">Recalculate ABC</button>
            </div>
        `;
        switchTab("overview");
    } else {
        // ADMIN
        document.getElementById("workspace-label").textContent = "Admin Command Center";
        document.getElementById("admin-directory-card").classList.remove("hidden");

        roleBanner.innerHTML = `
            <div>
                <strong>Full System Administration (${user.fullName})</strong>
                <p>Full access across SKU catalog pricing, warehouse FEFO operations, shrinkage audits, and staff directory.</p>
            </div>
            <div style="display:flex; gap:8px;">
                <button class="btn btn-primary" onclick="switchTab('catalog')">+ Register New SKU</button>
                <button class="btn btn-outline" onclick="switchTab('profile')">View Staff Directory</button>
            </div>
        `;
        switchTab("overview");
    }
}

// API HELPER
async function apiFetch(url, options = {}) {
    const headers = {
        "Authorization": authHeader,
        "Content-Type": "application/json",
        ...(options.headers || {})
    };
    const response = await fetch(url, { ...options, headers });
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;

    if (!response.ok) {
        throw new Error(data && data.error ? data.error : "Request failed (" + response.status + ")");
    }
    return data;
}

function showToast(message, type = "success") {
    const toast = document.getElementById("toast-banner");
    toast.textContent = message;
    toast.className = "toast " + type;
    toast.classList.remove("hidden");
    setTimeout(() => toast.classList.add("hidden"), 5000);
}

// NAVIGATION
function switchTab(tabName) {
    document.querySelectorAll(".tab-section").forEach(sec => sec.classList.add("hidden"));
    document.querySelectorAll(".nav-btn").forEach(btn => btn.classList.remove("active"));

    document.getElementById("tab-" + tabName).classList.remove("hidden");
    document.querySelector(`.nav-btn[data-tab="${tabName}"]`).classList.add("active");

    const roleTitles = {
        overview: currentUser.role === "INVENTORY_ANALYST" ? "Analyst Overview" :
                  currentUser.role === "WAREHOUSE_STAFF" ? "Warehouse Floor Summary" : "Executive Overview",
        products: "Stock & Reorder Levels",
        warehouse: "Warehouse Operations (Receive / FEFO)",
        audit: "Physical vs. System Shrinkage Audit",
        catalog: "Register New Product",
        profile: "Employee Profile & Shift Details"
    };
    document.getElementById("page-title").textContent = roleTitles[tabName];
    document.getElementById("page-subtitle").textContent =
        `Signed in as ${currentUser.fullName} (${currentUser.employeeCode}) • ${currentUser.role}`;
}

// DATA LOADING
async function refreshAllData() {
    try {
        const tasks = [loadDashboard(), loadProducts(), loadExpiringAlerts()];
        if (currentUser && currentUser.role === "ADMIN") {
            tasks.push(loadEmployeeDirectory());
        }
        await Promise.all(tasks);
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function loadDashboard() {
    const summary = await apiFetch("/api/analytics/dashboard");
    document.getElementById("kpi-products").textContent = summary.totalProducts;
    document.getElementById("kpi-units").textContent = summary.totalStockUnits;
    document.getElementById("kpi-value").textContent = Number(summary.totalInventoryValue).toFixed(2);
    document.getElementById("kpi-low-stock").textContent = summary.lowStockProducts;
    document.getElementById("kpi-expiring").textContent = summary.expiringSoonBatches;
    document.getElementById("kpi-shrinkage").textContent = Number(summary.totalShrinkageLoss).toFixed(2);

    if (currentUser.role !== "WAREHOUSE_STAFF") {
        renderAbcChart(summary.abcBreakdown);
    }
}

function renderAbcChart(abc) {
    const ctx = document.getElementById("abcChart").getContext("2d");
    if (abcChartInstance) {
        abcChartInstance.destroy();
    }
    abcChartInstance = new Chart(ctx, {
        type: "doughnut",
        data: {
            labels: ["Class A (High Value)", "Class B (Medium)", "Class C (Low/Bulk)"],
            datasets: [{
                data: [abc.classACount, abc.classBCount, abc.classCCount],
                backgroundColor: ["#2563eb", "#0ea5e9", "#94a3b8"]
            }]
        },
        options: {
            responsive: true,
            plugins: { legend: { position: "bottom" } }
        }
    });
}

async function recalculateAbc() {
    try {
        await apiFetch("/api/analytics/recalculate-abc", { method: "POST" });
        showToast("ABC classification updated across all SKUs.");
        await refreshAllData();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function loadExpiringAlerts() {
    const alerts = await apiFetch("/api/alerts/expiring?days=30");
    const tbody = document.getElementById("expiring-table-body");
    const hideFinance = currentUser.role === "WAREHOUSE_STAFF";

    if (!alerts.length) {
        tbody.innerHTML = `<tr><td colspan="6" class="empty-msg">No batches expiring within 30 days.</td></tr>`;
        return;
    }

    tbody.innerHTML = alerts.map(a => `
        <tr>
            <td><strong>${a.sku}</strong></td>
            <td>${a.batchNumber}</td>
            <td>${a.quantityRemaining}</td>
            <td>${a.expiryDate}</td>
            <td><span class="badge badge-danger">${a.daysUntilExpiry} days</span></td>
            ${hideFinance ? "" : `<td>${Number(a.atRiskValue).toFixed(2)}</td>`}
        </tr>
    `).join("");
}

async function loadProducts() {
    cachedProducts = await apiFetch("/api/products");
    const tbody = document.getElementById("products-table-body");

    tbody.innerHTML = cachedProducts.map(p => `
        <tr>
            <td><strong>${p.sku}</strong></td>
            <td>${p.name}</td>
            <td><span class="badge badge-abc">Class ${p.abcClass}</span></td>
            <td>${Number(p.unitPrice).toFixed(2)}</td>
            <td><strong>${p.currentStock}</strong></td>
            <td>${p.reorderPoint}</td>
            <td>${p.lowStockAlert
                ? `<span class="badge badge-low">REORDER NOW</span>`
                : `<span class="badge badge-ok">HEALTHY</span>`}</td>
            <td><button class="btn btn-outline btn-sm" onclick="inspectProduct(${p.id}, '${p.sku}')">Batches & Ledger</button></td>
        </tr>
    `).join("");

    const optionsHtml = cachedProducts.map(p =>
        `<option value="${p.id}">${p.sku} - ${p.name} (Stock: ${p.currentStock})</option>`
    ).join("");

    document.getElementById("receive-product").innerHTML = optionsHtml;
    document.getElementById("dispatch-product").innerHTML = optionsHtml;
    document.getElementById("audit-product").innerHTML = optionsHtml;

    if (cachedProducts.length > 0 && currentUser.role !== "WAREHOUSE_STAFF") {
        loadAuditHistory(cachedProducts[0].id);
    }
}

// INSPECT BATCHES & LEDGER
async function inspectProduct(productId, sku) {
    const hideFinance = currentUser.role === "WAREHOUSE_STAFF";
    try {
        const [batches, ledger] = await Promise.all([
            apiFetch(`/api/inventory/products/${productId}/batches`),
            apiFetch(`/api/inventory/products/${productId}/ledger`)
        ]);

        document.getElementById("inspector-title").textContent = `Traceability Inspector — ${sku}`;
        document.getElementById("inspector-batches").innerHTML = batches.length
            ? batches.map(b => `
                <tr>
                    <td>${b.batchNumber}</td>
                    <td>${b.quantityRemaining}</td>
                    ${hideFinance ? "" : `<td>${Number(b.costPrice).toFixed(2)}</td>`}
                    <td>${b.expiryDate}</td>
                    <td>${b.expired ? '<span class="badge badge-danger">EXPIRED</span>' : '<span class="badge badge-ok">VALID</span>'}</td>
                </tr>`).join("")
            : `<tr><td colspan="5" class="empty-msg">No batches recorded.</td></tr>`;

        document.getElementById("inspector-ledger").innerHTML = ledger.length
            ? ledger.map(l => `
                <tr>
                    <td><strong>${l.movementType}</strong></td>
                    <td>${l.batchNumber}</td>
                    <td>${l.quantityChange > 0 ? "+" + l.quantityChange : l.quantityChange}</td>
                    <td>${l.referenceNote || "-"}</td>
                </tr>`).join("")
            : `<tr><td colspan="4" class="empty-msg">No movements yet.</td></tr>`;

        document.getElementById("inspector-panel").classList.remove("hidden");
    } catch (err) {
        showToast(err.message, "error");
    }
}

function closeInspector() {
    document.getElementById("inspector-panel").classList.add("hidden");
}

// WAREHOUSE FORMS
document.getElementById("receive-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const payload = {
            productId: Number(document.getElementById("receive-product").value),
            batchNumber: document.getElementById("receive-batch").value,
            quantity: Number(document.getElementById("receive-qty").value),
            costPrice: Number(document.getElementById("receive-cost").value),
            expiryDate: document.getElementById("receive-expiry").value
        };
        const res = await apiFetch("/api/inventory/receive", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        showToast(`Batch ${res.batchNumber} received (+${res.quantityRemaining} units).`);
        e.target.reset();
        await refreshAllData();
    } catch (err) {
        showToast(err.message, "error");
    }
});

document.getElementById("dispatch-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const resultBox = document.getElementById("fefo-result");
    try {
        const payload = {
            productId: Number(document.getElementById("dispatch-product").value),
            quantity: Number(document.getElementById("dispatch-qty").value),
            movementType: document.getElementById("dispatch-type").value,
            referenceNote: document.getElementById("dispatch-note").value
        };
        const res = await apiFetch("/api/inventory/dispatch", {
            method: "POST",
            body: JSON.stringify(payload)
        });

        const breakdown = res.allocations
            .map(a => `• Deducted <strong>${a.deductedQuantity}</strong> from <strong>${a.batchNumber}</strong> (Exp: ${a.expiryDate})`)
            .join("<br>");

        resultBox.innerHTML = `<strong>FEFO Allocation Complete (${res.sku}):</strong><br>${breakdown}<br>Remaining Stock: <strong>${res.remainingStock}</strong>`;
        resultBox.classList.remove("hidden");
        showToast(`Dispatched ${res.totalDispatched} units using FEFO.`);
        e.target.reset();
        await refreshAllData();
    } catch (err) {
        showToast(err.message, "error");
    }
});

// SHRINKAGE AUDIT
document.getElementById("audit-product").addEventListener("change", (e) => {
    loadAuditHistory(e.target.value);
});

document.getElementById("audit-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const productId = Number(document.getElementById("audit-product").value);
    const resultBox = document.getElementById("audit-result");

    try {
        const payload = {
            productId: productId,
            physicalQuantity: Number(document.getElementById("audit-physical").value),
            note: document.getElementById("audit-note").value
        };
        const res = await apiFetch("/api/audits", {
            method: "POST",
            body: JSON.stringify(payload)
        });

        resultBox.innerHTML = `
            <strong>Audit Completed (${res.status}):</strong><br>
            System Count: ${res.systemQuantity} | Physical Count: ${res.physicalQuantity}<br>
            Variance: <strong>${res.variance}</strong> | Shrinkage: <strong>${res.shrinkagePercentage}%</strong><br>
            Financial Loss: <strong>${Number(res.financialLoss).toFixed(2)}</strong>
        `;
        resultBox.classList.remove("hidden");
        showToast("Cycle count saved and stock ledger reconciled.");
        e.target.reset();
        await refreshAllData();
        await loadAuditHistory(productId);
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function loadAuditHistory(productId) {
    try {
        const audits = await apiFetch(`/api/audits/products/${productId}`);
        const tbody = document.getElementById("audit-history-body");
        if (!audits.length) {
            tbody.innerHTML = `<tr><td colspan="6" class="empty-msg">No audits recorded for this SKU yet.</td></tr>`;
            return;
        }
        tbody.innerHTML = audits.map(a => `
            <tr>
                <td>${a.systemQuantity}</td>
                <td>${a.physicalQuantity}</td>
                <td><strong>${a.variance}</strong></td>
                <td>${a.shrinkagePercentage}%</td>
                <td>${Number(a.financialLoss).toFixed(2)}</td>
                <td><span class="badge ${a.variance < 0 ? 'badge-danger' : 'badge-ok'}">${a.status}</span></td>
            </tr>
        `).join("");
    } catch (err) {
        // Ignored when role lacks audit permission
    }
}

// ADD PRODUCT
document.getElementById("product-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const payload = {
            sku: document.getElementById("prod-sku").value,
            name: document.getElementById("prod-name").value,
            category: document.getElementById("prod-category").value,
            unitPrice: Number(document.getElementById("prod-price").value),
            avgDailySales: Number(document.getElementById("prod-daily-sales").value),
            leadTimeDays: Number(document.getElementById("prod-lead-time").value),
            safetyStock: Number(document.getElementById("prod-safety").value)
        };
        const created = await apiFetch("/api/products", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        showToast(`Product ${created.sku} created (Reorder Point: ${created.reorderPoint}).`);
        e.target.reset();
        await refreshAllData();
    } catch (err) {
        showToast(err.message, "error");
    }
});

// EMPLOYEE PROFILE UPDATE & ADMIN DIRECTORY
document.getElementById("profile-update-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const newPass = document.getElementById("prof-password-input").value;
    try {
        const payload = {
            email: document.getElementById("prof-email-input").value,
            phone: document.getElementById("prof-phone-input").value,
            newPassword: newPass || null
        };
        const updated = await apiFetch("/api/auth/profile", {
            method: "PUT",
            body: JSON.stringify(payload)
        });

        currentUser = updated;
        if (newPass) {
            authHeader = "Basic " + btoa(currentUser.username + ":" + newPass);
            document.getElementById("prof-password-input").value = "";
        }
        showToast("Employee profile updated successfully.");
        if (currentUser.role === "ADMIN") {
            await loadEmployeeDirectory();
        }
    } catch (err) {
        showToast(err.message, "error");
    }
});

async function loadEmployeeDirectory() {
    const employees = await apiFetch("/api/auth/employees");
    const tbody = document.getElementById("employee-directory-body");
    tbody.innerHTML = employees.map(emp => `
        <tr>
            <td><strong>${emp.employeeCode || "-"}</strong></td>
            <td>${emp.fullName || emp.username}</td>
            <td><span class="badge badge-abc">${emp.role}</span></td>
            <td>${emp.department || "-"}</td>
            <td>${emp.warehouseZone || "-"}</td>
            <td>${emp.shiftTiming || "-"}</td>
            <td>${emp.email || "-"}<br><small>${emp.phone || ""}</small></td>
        </tr>
    `).join("");
}

// CSV EXPORT
function exportProductsCsv() {
    if (!cachedProducts.length) return;
    const headers = ["SKU", "Name", "Category", "ABC Class", "Unit Price", "Current Stock", "Reorder Point", "Low Stock Alert"];
    const rows = cachedProducts.map(p => [
        p.sku, `"${p.name}"`, `"${p.category || ""}"`, p.abcClass, p.unitPrice, p.currentStock, p.reorderPoint, p.lowStockAlert
    ]);
    const csv = [headers.join(","), ...rows.map(r => r.join(","))].join("\n");
    const blob = new Blob([csv], { type: "text/csv" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = "inventory_status_report.csv";
    link.click();
}