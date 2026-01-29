// Minimal UI helper for local testing.
// No build tooling; served directly by the WAR.

let token = null;
let lastParcelId = null;

function apiBase() {
  // WAR context: /maildock
  return window.location.origin + window.location.pathname.replace(/\/$/, '') + '/api';
}

function tenantId() {
  return document.getElementById('tenantId').value.trim();
}

async function req(path, options = {}) {
  const headers = Object.assign({}, options.headers || {});
  headers['X-Tenant-Id'] = tenantId();
  if (token) headers['Authorization'] = 'Bearer ' + token;
  return fetch(apiBase() + path, Object.assign({}, options, { headers }));
}

function prettyJson(obj) {
  return JSON.stringify(obj, null, 2);
}

async function main() {
  document.getElementById('btnStatus').onclick = async () => {
    const out = document.getElementById('statusOut');
    out.textContent = 'Loading...';
    const h = await fetch(apiBase().replace(/\/api$/, '') + '/api/health').then(r => r.json());
    const rd = await fetch(apiBase().replace(/\/api$/, '') + '/api/ready').then(r => r.json());
    out.textContent = prettyJson({ health: h, ready: rd });
  };

  document.getElementById('btnLogin').onclick = async () => {
    const out = document.getElementById('loginOut');
    out.textContent = 'Logging in...';
    const email = document.getElementById('email').value.trim();
    const password = document.getElementById('password').value;
    const res = await req('/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password })
    });
    const json = await res.json().catch(() => ({}));
    if (res.ok && json.token) token = json.token;
    out.textContent = prettyJson({ status: res.status, body: json, tokenSet: !!token });
  };

  document.getElementById('btnMe').onclick = async () => {
    const out = document.getElementById('meOut');
    const res = await req('/auth/me');
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnCreateParcel').onclick = async () => {
    const out = document.getElementById('parcelOut');
    const carrier = document.getElementById('carrier').value.trim();
    const res = await req('/parcels', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ carrier })
    });
    const body = await res.json().catch(() => ({}));
    if (res.ok && body.parcelId) {
      lastParcelId = body.parcelId;
      const input = document.getElementById('parcelId');
      if (input) input.value = lastParcelId;
    }
    out.textContent = prettyJson({ status: res.status, body });
  };

  const parcelId = () => {
    const el = document.getElementById('parcelId');
    if (!el) return lastParcelId;
    const v = el.value.trim();
    return v || lastParcelId;
  };

  document.getElementById('btnListParcels').onclick = async () => {
    const out = document.getElementById('parcelsOut');
    const res = await req('/parcels');
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnDeliver').onclick = async () => {
    const out = document.getElementById('deliverOut');
    const id = parcelId();
    if (!id) { out.textContent = 'No parcel id.'; return; }
    const res = await req(`/parcels/${encodeURIComponent(id)}/deliver`, { method: 'POST' });
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnPickup').onclick = async () => {
    const out = document.getElementById('pickupOut');
    const id = parcelId();
    if (!id) { out.textContent = 'No parcel id.'; return; }
    const pickedUpBy = document.getElementById('pickedUpBy').value.trim();
    const res = await req(`/parcels/${encodeURIComponent(id)}/pickup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pickedUpBy })
    });
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnEvents').onclick = async () => {
    const out = document.getElementById('eventsOut');
    const id = parcelId();
    if (!id) { out.textContent = 'No parcel id.'; return; }
    const res = await req(`/parcels/${encodeURIComponent(id)}/events`);
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnNotifications').onclick = async () => {
    const out = document.getElementById('notifOut');
    const res = await req('/notifications');
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };

  document.getElementById('btnMetrics').onclick = async () => {
    const out = document.getElementById('metricsOut');
    const res = await req('/metrics');
    out.textContent = prettyJson({ status: res.status, body: await res.json().catch(() => ({})) });
  };
}

main();
