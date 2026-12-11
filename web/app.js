// Shelfwise front end. Talks to the Java server through /api.

const GENRE_COLORS = {
  Fiction: "#c0612f",
  Science: "#3b6e8f",
  Technology: "#24463c",
  History: "#c9952e",
  Other: "#8a7f6c",
};
const MAGAZINE_COLOR = "#7b4f6e";
const AVATAR_COLORS = ["#24463c", "#b4532a", "#3b6e8f", "#7b4f6e", "#8a6418", "#3f7a52"];

const state = {
  view: "catalogue",
  show: "all",
  query: "",
  lendItem: null,
};

const $ = (sel) => document.querySelector(sel);

// ---------- helpers ----------

function esc(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

function niceDate(iso) {
  const d = new Date(iso + "T00:00:00");
  return d.toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
}

async function api(path, options = {}) {
  const res = await fetch("/api" + path, options);
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

function post(path, fields) {
  return api(path, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams(fields),
  });
}

let toastTimer;
function toast(message, bad = false) {
  const t = $("#toast");
  t.textContent = message;
  t.classList.toggle("bad", bad);
  t.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.remove("show"), 2800);
}

function debounce(fn, ms) {
  let id;
  return (...args) => { clearTimeout(id); id = setTimeout(() => fn(...args), ms); };
}

// ---------- navigation ----------

document.querySelectorAll(".tab").forEach((tab) => {
  tab.addEventListener("click", () => showView(tab.dataset.view));
});

function showView(name) {
  state.view = name;
  document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("is-active", t.dataset.view === name));
  document.querySelectorAll(".view").forEach((v) => v.classList.toggle("is-shown", v.id === "view-" + name));
  refresh();
}

async function refresh() {
  try {
    if (state.view === "catalogue") await loadCatalogue();
    if (state.view === "loans") await loadLoans();
    if (state.view === "members") await loadMembers();
    if (state.view === "reports") await loadReports();
    await updateBadge();
  } catch (err) {
    toast("Can't reach the server. Is it still running?", true);
  }
}

async function updateBadge() {
  const s = await api("/stats");
  const badge = $("#overdueBadge");
  badge.hidden = s.overdue === 0;
  badge.textContent = s.overdue;
  $("#catalogueCount").textContent =
    `${s.totalItems} items · ${s.available} on the shelf · ${s.onLoan} lent out`;
}

// ---------- catalogue ----------

async function loadCatalogue() {
  const params = new URLSearchParams({ q: state.query, show: state.show });
  const items = await api("/items?" + params);
  const list = $("#itemList");

  if (items.length === 0) {
    list.innerHTML = `<li class="empty">${state.query ? "Nothing matches “" + esc(state.query) + "”." : "No items here yet."}</li>`;
    return;
  }

  list.innerHTML = items.map((it) => {
    const color = it.type === "MAGAZINE" ? MAGAZINE_COLOR : (GENRE_COLORS[it.genre] || GENRE_COLORS.Other);
    const meta = it.type === "BOOK"
      ? `<b>${esc(it.author)}</b> · ${it.year} · ${esc(it.genre)}`
      : `Magazine · Issue ${it.issue} · ${it.year}`;

    let status, action;
    if (it.available) {
      status = `<span class="tag tag-ok">On shelf</span>`;
      action = `<button class="btn btn-ghost btn-small" data-lend="${esc(it.id)}" data-title="${esc(it.title)}" data-days="${it.loanDays}">Lend</button>
                <button class="btn btn-rust btn-small" data-remove="${esc(it.id)}" data-title="${esc(it.title)}" title="Remove from catalogue">✕</button>`;
    } else {
      const cls = it.overdue ? "tag-late" : "tag-out";
      const label = it.overdue ? "Overdue" : "Due " + niceDate(it.dueDate);
      status = `<span class="tag ${cls}" title="With ${esc(it.borrowedBy)}">${label}</span>`;
      action = `<button class="btn btn-ghost btn-small" data-return="${esc(it.id)}">Return</button>`;
    }

    return `<li class="book">
        <div class="spine" style="background:${color}"></div>
        <div>
          <p class="book-title">${esc(it.title)}</p>
          <div class="book-meta"><span class="id">${esc(it.id)}</span> ${meta}${it.available ? "" : " · with " + esc(it.borrowedBy)}</div>
        </div>
        <div class="book-side">${status}${action}</div>
      </li>`;
  }).join("");
}

$("#search").addEventListener("input", debounce((e) => {
  state.query = e.target.value;
  loadCatalogue();
}, 200));

$("#showFilter").addEventListener("click", (e) => {
  const chip = e.target.closest(".chip");
  if (!chip) return;
  state.show = chip.dataset.show;
  document.querySelectorAll("#showFilter .chip").forEach((c) => c.classList.toggle("is-on", c === chip));
  loadCatalogue();
});

$("#itemList").addEventListener("click", async (e) => {
  const btn = e.target.closest("button");
  if (!btn) return;

  if (btn.dataset.lend) openLend(btn.dataset.lend, btn.dataset.title, btn.dataset.days);
  if (btn.dataset.return) returnItem(btn.dataset.return);
  if (btn.dataset.remove) {
    if (!confirm(`Remove “${btn.dataset.title}” from the catalogue?`)) return;
    try {
      await api("/items/" + encodeURIComponent(btn.dataset.remove), { method: "DELETE" });
      toast("Removed from the catalogue");
      refresh();
    } catch (err) { toast(err.message, true); }
  }
});

async function returnItem(itemId) {
  try {
    const r = await post("/return", { itemId });
    toast(r.fine > 0 ? `Returned late. Collect a fine of ₹${r.fine}.` : "Returned on time. Thank you!", r.fine > 0);
    refresh();
  } catch (err) { toast(err.message, true); }
}

// ---------- add item dialog ----------

const itemDialog = $("#itemDialog");
const itemForm = $("#itemForm");

$("#openAddItem").addEventListener("click", () => {
  itemForm.reset();
  $("#itemError").textContent = "";
  syncItemType();
  itemDialog.showModal();
  itemForm.elements.title.focus();
});

itemForm.addEventListener("change", (e) => { if (e.target.name === "type") syncItemType(); });

function syncItemType() {
  const isBook = itemForm.elements.type.value === "BOOK";
  itemForm.querySelector(".book-only").hidden = !isBook;
  itemForm.querySelector(".mag-only").hidden = isBook;
  itemForm.elements.author.required = isBook;
  itemForm.elements.issue.required = !isBook;
}

itemForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = Object.fromEntries(new FormData(itemForm));
  try {
    const item = await post("/items", data);
    itemDialog.close();
    toast(`Added “${item.title}” as ${item.id}`);
    refresh();
  } catch (err) {
    $("#itemError").textContent = err.message;
  }
});

document.querySelectorAll("[data-close]").forEach((b) =>
  b.addEventListener("click", () => b.closest("dialog").close()));

async function loadGenres() {
  const genres = await api("/genres");
  $("#genreSelect").innerHTML = genres.map((g) => `<option value="${g.value}">${esc(g.label)}</option>`).join("");
}

// ---------- lend dialog ----------

const lendDialog = $("#lendDialog");

async function openLend(itemId, title, days) {
  state.lendItem = itemId;
  $("#lendTitle").textContent = title;
  $("#lendError").textContent = "";

  const due = new Date();
  due.setDate(due.getDate() + Number(days));
  $("#lendHint").textContent = `Due back on ${due.toLocaleDateString("en-IN", { day: "numeric", month: "long" })} (${days} days).`;

  const members = await api("/members");
  const select = $("#lendMember");
  if (members.length === 0) {
    select.innerHTML = `<option value="">No members yet</option>`;
  } else {
    select.innerHTML = members.map((m) =>
      `<option value="${esc(m.id)}" ${m.canBorrow ? "" : "disabled"}>
         ${esc(m.name)} (${m.borrowed.length}/${m.limit})${m.canBorrow ? "" : " – limit reached"}
       </option>`).join("");
    const firstFree = members.find((m) => m.canBorrow);
    if (firstFree) select.value = firstFree.id;
  }
  lendDialog.showModal();
}

$("#lendForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const r = await post("/borrow", { itemId: state.lendItem, memberId: $("#lendMember").value });
    lendDialog.close();
    toast("Lent out. Due " + niceDate(r.dueDate));
    refresh();
  } catch (err) {
    $("#lendError").textContent = err.message;
  }
});

// ---------- loans ----------

async function loadLoans() {
  const loans = await api("/loans");
  const rows = $("#loanRows");
  if (loans.length === 0) {
    rows.innerHTML = `<tr><td colspan="6" class="empty" style="border:0">Everything is on the shelf.</td></tr>`;
    return;
  }
  rows.innerHTML = loans.map((l) => {
    let status;
    if (l.overdue) status = `<span class="tag tag-late">${-l.daysLeft} days late · ₹${l.fineSoFar}</span>`;
    else if (l.daysLeft === 0) status = `<span class="tag tag-out">Due today</span>`;
    else status = `<span class="tag tag-ok">${l.daysLeft} days left</span>`;

    return `<tr class="${l.overdue ? "late" : ""}">
        <td><div class="t">${esc(l.title)}</div><div class="member-id">${esc(l.itemId)}</div></td>
        <td>${esc(l.memberName)}</td>
        <td>${niceDate(l.borrowDate)}</td>
        <td>${niceDate(l.dueDate)}</td>
        <td>${status}</td>
        <td><button class="btn btn-ghost btn-small" data-return="${esc(l.itemId)}">Return</button></td>
      </tr>`;
  }).join("");
}

$("#loanRows").addEventListener("click", (e) => {
  const btn = e.target.closest("[data-return]");
  if (btn) returnItem(btn.dataset.return);
});

// ---------- members ----------

function initials(name) {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join("");
}

async function loadMembers() {
  const members = await api("/members");
  const box = $("#memberCards");
  if (members.length === 0) {
    box.innerHTML = `<p class="empty">No members yet. Register the first one above.</p>`;
    return;
  }
  box.innerHTML = members.map((m, i) => {
    const used = m.borrowed.length;
    const quota = Array.from({ length: m.limit }, (_, k) => `<i class="${k < used ? "used" : ""}"></i>`).join("");
    const list = used
      ? `<ul>${m.borrowed.map((b) => `<li>${esc(b.title)}</li>`).join("")}</ul>`
      : `<p class="none">Nothing borrowed</p>`;
    return `<article class="member">
        <div class="member-top">
          <div class="avatar" style="background:${AVATAR_COLORS[i % AVATAR_COLORS.length]}">${esc(initials(m.name))}</div>
          <div><div class="member-name">${esc(m.name)}</div><div class="member-id">${esc(m.id)} · ${used}/${m.limit} items</div></div>
        </div>
        <div class="quota ${m.canBorrow ? "" : "full"}">${quota}</div>
        ${list}
        <button class="btn btn-rust btn-small" data-remove-member="${esc(m.id)}" data-name="${esc(m.name)}" ${used ? "disabled title='Has items to return'" : ""}>Remove</button>
      </article>`;
  }).join("");
}

$("#memberForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const form = e.target;
  try {
    const m = await post("/members", { name: form.elements.name.value });
    form.reset();
    toast(`${m.name} registered as ${m.id}`);
    loadMembers();
  } catch (err) { toast(err.message, true); }
});

$("#memberCards").addEventListener("click", async (e) => {
  const btn = e.target.closest("[data-remove-member]");
  if (!btn) return;
  if (!confirm(`Remove member ${btn.dataset.name}?`)) return;
  try {
    await api("/members/" + encodeURIComponent(btn.dataset.removeMember), { method: "DELETE" });
    toast("Member removed");
    loadMembers();
  } catch (err) { toast(err.message, true); }
});

// ---------- reports ----------

async function loadReports() {
  const s = await api("/stats");

  const figures = [
    ["Items in collection", s.totalItems],
    ["On the shelf", s.available],
    ["Lent out", s.onLoan],
    ["Members", s.members],
    ["Overdue", s.overdue, s.overdue > 0],
    ["Fines pending", "₹" + s.finesDue, s.finesDue > 0],
  ];
  $("#figures").innerHTML = figures.map(([label, value, warn]) =>
    `<div class="figure ${warn ? "warn" : ""}"><b>${value}</b><span>${label}</span></div>`).join("");

  const entries = Object.entries(s.byGenre).sort((a, b) => b[1] - a[1]);
  const max = Math.max(1, ...entries.map((e) => e[1]));
  $("#genreBars").innerHTML = entries.length
    ? entries.map(([g, n]) => `<div class="bar-row">
          <span>${esc(g)}</span>
          <div class="bar-track"><div class="bar-fill" style="width:${(n / max) * 100}%;background:${GENRE_COLORS[g] || GENRE_COLORS.Other}"></div></div>
          <b>${n}</b>
        </div>`).join("")
    : `<p class="none">No books yet.</p>`;

  const total = Math.max(1, s.totalItems);
  const late = s.overdue;
  const outOnTime = s.onLoan - late;
  const parts = [
    ["On the shelf", s.available, "#3f7a52"],
    ["Lent out", outOnTime, "#c9952e"],
    ["Overdue", late, "#b4532a"],
  ];
  $("#statusBar").innerHTML =
    `<div class="split">${parts.map(([, n, c]) => `<div style="width:${(n / total) * 100}%;background:${c}"></div>`).join("")}</div>
     <div class="legend">${parts.map(([l, n, c]) => `<div><span style="background:${c}"></span>${l}: <b>${n}</b></div>`).join("")}</div>
     <p class="hint" style="margin-top:12px">${Object.entries(s.byType).map(([t, n]) => `${n} ${t.toLowerCase()}${n === 1 ? "" : "s"}`).join(" · ")}</p>`;
}

// ---------- start ----------

$("#today").textContent = new Date().toLocaleDateString("en-IN", { weekday: "long", day: "numeric", month: "long" });
loadGenres().catch(() => {});
refresh();
