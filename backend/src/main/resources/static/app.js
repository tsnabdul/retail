(() => {
  const $ = (id) => document.getElementById(id);
  const money = (n) => "₹" + Number(n).toFixed(2);
  const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

  let token = localStorage.getItem("tr_token");
  let user = JSON.parse(localStorage.getItem("tr_user") || "null");
  let vendor = null;
  let cart = {}; // productId -> {name, price, qty}
  let authMode = "login";
  let pollTimer = null;

  async function api(path, opts = {}) {
    const headers = { "Content-Type": "application/json" };
    if (token) headers.Authorization = "Bearer " + token;
    const res = await fetch("/api" + path, { ...opts, headers });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401 && token) logout(true);
    if (!res.ok) throw new Error(data.error || "Request failed (" + res.status + ")");
    return data;
  }
  const post = (path, body) => api(path, { method: "POST", body: JSON.stringify(body) });

  function toast(msg) {
    const t = $("toast");
    t.textContent = msg;
    t.classList.add("show");
    setTimeout(() => t.classList.remove("show"), 2600);
  }

  // ---------- auth ----------
  function renderAccount() {
    $("account").innerHTML = user
      ? `<span class="muted">Hi, ${esc(user.name)}</span> <button id="logout">Log out</button>`
      : `<button id="login" class="primary">Log in</button>`;
    if (user) $("logout").onclick = () => logout();
    else $("login").onclick = () => openAuth();
  }
  function logout(expired) {
    token = null; user = null;
    localStorage.removeItem("tr_token"); localStorage.removeItem("tr_user");
    renderAccount();
    if (expired) toast("Session expired. Please log in again.");
  }
  function openAuth(mode = "login") {
    authMode = mode;
    $("authTitle").textContent = mode === "login" ? "Log in" : "Create account";
    $("aName").classList.toggle("hidden", mode === "login");
    $("authSwitch").textContent = mode === "login" ? "New here? Create an account" : "Have an account? Log in";
    $("authErr").textContent = "";
    $("authModal").classList.remove("hidden");
  }
  function needLogin() {
    if (token) return false;
    openAuth();
    return true;
  }
  $("authClose").onclick = () => $("authModal").classList.add("hidden");
  $("authSwitch").onclick = () => openAuth(authMode === "login" ? "register" : "login");
  $("authGo").onclick = async () => {
    try {
      const body = { phone: $("aPhone").value, password: $("aPass").value };
      if (authMode === "register") body.name = $("aName").value;
      const r = await post("/auth/" + authMode, body);
      token = r.token; user = r.user;
      localStorage.setItem("tr_token", token);
      localStorage.setItem("tr_user", JSON.stringify(user));
      $("authModal").classList.add("hidden");
      renderAccount();
      toast("Welcome, " + user.name);
    } catch (e) { $("authErr").textContent = e.message; }
  };

  // ---------- tabs ----------
  document.querySelectorAll("#tabs button").forEach((b) => {
    b.onclick = () => {
      document.querySelectorAll("#tabs button").forEach((x) => x.classList.toggle("active", x === b));
      ["order", "ride", "trips", "activity"].forEach((t) => $("tab-" + t).classList.toggle("hidden", t !== b.dataset.tab));
      clearInterval(pollTimer);
      if (b.dataset.tab === "activity") {
        if (needLogin()) return;
        loadActivity();
        pollTimer = setInterval(loadActivity, 8000); // live-ish order/ride tracking
      }
    };
  });

  // ---------- vendors & menu ----------
  async function loadVendors() {
    const list = await api(`/vendors?q=${encodeURIComponent($("q").value)}&type=${$("type").value}`);
    $("vendors").innerHTML = list.map((v) => `
      <div class="card click" data-id="${v.id}">
        <h3>${esc(v.name)}</h3>
        <span class="tag">${esc(v.type)}</span>
        <span class="tag ${v.openNow ? "" : "warn"}">${v.openNow ? "Open" : "Closed"}</span>
        <p class="muted">${esc(v.address)} · ★ ${v.rating}</p>
      </div>`).join("") || `<p class="muted">Nothing found.</p>`;
    $("vendors").querySelectorAll(".card").forEach((c) => {
      c.onclick = () => openVendor(list.find((v) => v.id == c.dataset.id));
    });
  }
  async function openVendor(v) {
    if (vendor && vendor.id !== v.id) cart = {};
    vendor = v;
    $("menuTitle").textContent = v.name;
    $("menuPane").classList.remove("hidden");
    const items = await api(`/vendors/${v.id}/products`);
    $("menu").innerHTML = items.map((p) => `
      <div class="row"><span>${esc(p.name)}<br><span class="muted">${money(p.price)}</span></span>
      <button data-id="${p.id}">Add</button></div>`).join("");
    $("menu").querySelectorAll("button").forEach((b) => {
      b.onclick = () => {
        const p = items.find((i) => i.id == b.dataset.id);
        cart[p.id] = cart[p.id] || { name: p.name, price: p.price, qty: 0 };
        cart[p.id].qty++;
        renderCart();
      };
    });
    renderCart();
  }
  function renderCart() {
    const ids = Object.keys(cart);
    if (!ids.length) { $("cart").textContent = "Empty"; return; }
    let sub = 0;
    $("cart").innerHTML = ids.map((id) => {
      const c = cart[id]; sub += c.price * c.qty;
      return `<div class="row"><span>${esc(c.name)} × ${c.qty}</span>
              <span>${money(c.price * c.qty)} <button data-rm="${id}">−</button></span></div>`;
    }).join("") + `<div class="row"><b>Subtotal</b><b>${money(sub)}</b></div><div class="muted">+ ₹30 delivery</div>`;
    $("cart").querySelectorAll("[data-rm]").forEach((b) => {
      b.onclick = () => { if (--cart[b.dataset.rm].qty <= 0) delete cart[b.dataset.rm]; renderCart(); };
    });
  }
  $("checkout").onclick = async () => {
    if (needLogin()) return;
    try {
      const items = Object.entries(cart).map(([productId, c]) => ({ productId: Number(productId), qty: c.qty }));
      const o = await post("/orders", { vendorId: vendor.id, address: $("address").value, items });
      cart = {}; renderCart();
      toast("Order #" + o.id + " placed · " + money(o.total));
    } catch (e) { toast(e.message); }
  };
  $("q").oninput = loadVendors;
  $("type").onchange = loadVendors;

  // ---------- rides ----------
  $("estimate").onclick = async () => {
    try {
      const r = await post("/rides/estimate", { distanceKm: Number($("km").value), vehicle: $("vehicle").value });
      $("fare").textContent = money(r.fare);
    } catch (e) { toast(e.message); }
  };
  $("bookRide").onclick = async () => {
    if (needLogin()) return;
    try {
      const r = await post("/rides", { pickup: $("pickup").value, dropoff: $("dropoff").value,
        distanceKm: Number($("km").value), vehicle: $("vehicle").value });
      $("fare").textContent = money(r.fare);
      toast("Ride #" + r.id + " requested");
    } catch (e) { toast(e.message); }
  };

  // ---------- intercity ----------
  async function loadTrips() {
    const qs = new URLSearchParams({ origin: $("from").value, destination: $("to").value });
    if ($("date").value) qs.set("date", $("date").value);
    try {
      const list = await api("/trips?" + qs);
      $("tripList").innerHTML = list.map((t) => `
        <div class="card">
          <h3>${esc(t.origin)} → ${esc(t.destination)}</h3>
          <p class="muted">${new Date(t.departAt).toLocaleString()} · ${esc(t.operator)}</p>
          <p><b>${money(t.pricePerSeat)}</b> / seat · ${t.seatsAvailable} left</p>
          <button class="primary" data-id="${t.id}">Book 1 seat</button>
        </div>`).join("") || `<p class="muted">No trips match.</p>`;
      $("tripList").querySelectorAll("button").forEach((b) => {
        b.onclick = async () => {
          if (needLogin()) return;
          try { const r = await post(`/trips/${b.dataset.id}/book`, { seats: 1 }); toast("Booked · " + money(r.total)); loadTrips(); }
          catch (e) { toast(e.message); }
        };
      });
    } catch (e) { toast(e.message); }
  }
  $("searchTrips").onclick = loadTrips;

  // ---------- activity ----------
  async function loadActivity() {
    try {
      const [orders, rides, bookings] = await Promise.all([api("/orders"), api("/rides"), api("/bookings")]);
      $("myOrders").innerHTML = orders.map((o) => `
        <div class="card"><h3>#${o.id} · ${esc(o.vendorName)}</h3>
        <span class="tag">${esc(o.status.replaceAll("_", " "))}</span>
        <p class="muted">${o.items.map((i) => esc(i.name) + " ×" + i.qty).join(", ")}</p>
        <b>${money(o.total)}</b></div>`).join("") || `<p class="muted">No orders yet.</p>`;
      $("myRides").innerHTML = rides.map((r) => `
        <div class="card"><h3>${esc(r.pickup)} → ${esc(r.dropoff)}</h3>
        <span class="tag">${esc(r.status.replaceAll("_", " "))}</span>
        <p class="muted">${esc(r.vehicle)} · ${r.distanceKm} km</p><b>${money(r.fare)}</b></div>`).join("") || `<p class="muted">No rides yet.</p>`;
      $("myBookings").innerHTML = bookings.map((b) => `
        <div class="card"><h3>Booking #${b.id}</h3><span class="tag">${esc(b.status)}</span>
        <p class="muted">Trip ${b.tripId} · ${b.seats} seat(s)</p><b>${money(b.total)}</b></div>`).join("") || `<p class="muted">No bookings yet.</p>`;
    } catch (e) { /* login errors already handled in api() */ }
  }

  renderAccount();
  loadVendors();
})();
