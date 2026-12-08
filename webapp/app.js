// GaadiGo web app: plain JavaScript, no libraries.
// Every number comes from the Java server (/api/...). Every request says which mode the page
// is in (USER or ADMIN); the server checks that role's permissions before it does anything.
// User-typed text is always put on the page with textContent, never as HTML.
"use strict";

var ROLE_HEADER = "X-GaadiGo-Role";
var CUSTOMER_HEADER = "X-GaadiGo-Customer";

var state = {
  role: "USER",                       // the site always opens in user mode
  customerId: localStorage.getItem("gaadigo-customer") || "CUST-501",
  config: null, access: null,
  vehicles: [], me: null,             // user mode
  customers: [], rentals: [], summary: null   // admin mode
};

var filters = { category: "ALL", text: "", segments: [], min: "", max: "", readyOnly: false, sort: "recommended" };

// Which permission each page needs. The page list for a role comes from the server's RBAC table.
var VIEW_PERMISSION = {
  browse: "BROWSE_VEHICLES", trips: "VIEW_OWN_RENTALS",
  overview: "VIEW_REPORTS", returns: "RETURN_VEHICLE", fleet: "MANAGE_FLEET",
  rentals: "VIEW_ALL_RENTALS", customers: "VIEW_CUSTOMERS", access: "VIEW_REPORTS"
};
var PANEL_VIEWS = { USER: ["browse", "trips"], ADMIN: ["overview", "returns", "fleet", "rentals", "customers", "access"] };

// ================= Small helpers =================

function $(selector, root) { return (root || document).querySelector(selector); }
function $all(selector, root) { return Array.prototype.slice.call((root || document).querySelectorAll(selector)); }

function el(tag, props) {
  var node = document.createElement(tag);
  if (props) {
    Object.keys(props).forEach(function (key) {
      if (key === "className") { node.className = props[key]; }
      else if (key === "text") { node.textContent = props[key]; }
      else if (key.indexOf("on") === 0) { node.addEventListener(key.slice(2), props[key]); }
      else { node.setAttribute(key, props[key]); }
    });
  }
  for (var i = 2; i < arguments.length; i++) {
    var child = arguments[i];
    if (child === null || child === undefined || child === false) { continue; }
    node.appendChild(typeof child === "string" ? document.createTextNode(child) : child);
  }
  return node;
}

var SVG_NS = "http://www.w3.org/2000/svg";
function svg(tag, attrs) {
  var node = document.createElementNS(SVG_NS, tag);
  Object.keys(attrs || {}).forEach(function (key) { node.setAttribute(key, attrs[key]); });
  for (var i = 2; i < arguments.length; i++) { node.appendChild(arguments[i]); }
  return node;
}

function money(amount) {
  return "Rs. " + Number(amount).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
function plural(n, word) { return n + " " + word + (n === 1 ? "" : "s"); }
function titleCase(word) { return word ? word.charAt(0) + word.slice(1).toLowerCase() : ""; }
function initials(name) {
  var parts = name.trim().split(/\s+/);
  return (parts[0].charAt(0) + (parts.length > 1 ? parts[parts.length - 1].charAt(0) : "")).toUpperCase();
}

var TYPE_NAME = { CAR: "Car", BIKE: "Bike", TRUCK: "Truck" };
var TYPE_PLURAL = { CAR: "Cars", BIKE: "Bikes", TRUCK: "Trucks" };

function niceDetails(v) {
  return v.details.replace("PETROL", "petrol").replace("DIESEL", "diesel").replace(/\bEV\b/, "electric");
}

var toastTimer = null;
function toast(message, isError) {
  var box = $("#toast");
  box.textContent = message;
  box.className = "toast" + (isError ? " is-error" : "");
  box.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(function () { box.hidden = true; }, 4500);
}

function say(target, message, isError) {
  target.textContent = message;
  target.className = "form-msg " + (isError ? "is-error" : "is-ok");
}

// ================= Talking to the Java server =================

function api(path, fields, customerId) {
  var headers = {};
  headers[ROLE_HEADER] = state.role;
  var who = customerId !== undefined ? customerId : state.customerId;
  if (who) { headers[CUSTOMER_HEADER] = who; }
  var options = { method: "GET", headers: headers };
  if (fields) {
    options.method = "POST";
    headers["Content-Type"] = "application/x-www-form-urlencoded";
    options.body = new URLSearchParams(fields).toString();
  }
  return fetch(path, options).then(function (response) {
    $("#offline").hidden = true;
    return response.json().then(function (data) {
      if (!response.ok) { throw new Error(data.error || "The server said no (" + response.status + ")."); }
      return data;
    });
  }, function () {
    $("#offline").hidden = false;
    throw new Error("The GaadiGo server is not answering.");
  });
}

function formFields(form) {
  var fields = {};
  new FormData(form).forEach(function (value, key) { fields[key] = value; });
  return fields;
}

// true if the current role has the permission (from the server's Role enum).
function roleCan(permission) {
  if (!state.access) { return false; }
  for (var i = 0; i < state.access.roles.length; i++) {
    var role = state.access.roles[i];
    if (role.name === state.role) { return role.permissions.indexOf(permission) >= 0; }
  }
  return false;
}

function loadData() {
  var jobs = [api("/api/vehicles").then(function (list) { state.vehicles = list; })];
  if (state.role === "USER") {
    if (state.customerId) {
      jobs.push(api("/api/me").then(function (me) { state.me = me; }, function () { state.me = null; }));
    } else {
      state.me = null;
    }
  } else {
    jobs.push(api("/api/customers").then(function (list) { state.customers = list; }));
    jobs.push(api("/api/rentals").then(function (list) { state.rentals = list; }));
    jobs.push(api("/api/summary").then(function (s) { state.summary = s; }));
  }
  return Promise.all(jobs).then(renderAll, function (error) { toast(error.message, true); });
}

function vehicleById(id) {
  for (var i = 0; i < state.vehicles.length; i++) { if (state.vehicles[i].id === id) { return state.vehicles[i]; } }
  return null;
}

// ================= Number plates and vehicle pictures =================

function plate(vehicleId) {
  var v = vehicleById(vehicleId);
  var kind = "private";
  if (v && v.type === "TRUCK") { kind = "commercial"; }
  else if (v && v.electric) { kind = "ev"; }
  return el("span", { className: "plate plate--" + kind },
    el("span", { className: "plate-ind", "aria-hidden": "true", text: "IND" }),
    el("span", { className: "plate-num", text: vehicleId }));
}

// Paint colours real vehicles come in. The same vehicle always gets the same colour.
var PAINTS = ["#F4F4F1", "#B8BDC3", "#7E2F2F", "#2F4C7A", "#55595F", "#24272B", "#C7A54A", "#3F6B4E", "#A94A2C"];
function paintFor(id) {
  var sum = 0;
  for (var i = 0; i < id.length; i++) { sum = (sum * 31 + id.charCodeAt(i)) % 9973; }
  return PAINTS[sum % PAINTS.length];
}

var INK = "#2B3036";
var GLASS = "#C9D6E2";

function wheel(cx, cy, r) {
  return svg("g", {},
    svg("circle", { cx: cx, cy: cy, r: r, fill: "#202327" }),
    svg("circle", { cx: cx, cy: cy, r: r * 0.42, fill: "#A9B0B8" }));
}

// Simple side views drawn with SVG shapes: one drawing per type, coloured per vehicle.
function vehicleArt(v) {
  var paint = paintFor(v.id);
  var art = svg("svg", { viewBox: "0 0 160 90", "aria-hidden": "true", focusable: "false" });
  art.appendChild(svg("ellipse", { cx: 80, cy: 76, rx: 66, ry: 4, fill: "rgba(0,0,0,0.14)" }));
  if (v.type === "CAR") {
    art.appendChild(svg("path", { d: "M14 62V50q0-7 8-9l22-4 16-15q4-3 10-3h36q6 0 10 4l14 14 10 3q8 2 8 10v12q0 3-3 3H17q-3 0-3-3z", fill: paint, stroke: INK, "stroke-width": 1.6 }));
    art.appendChild(svg("path", { d: "M64 25h22v12H50z", fill: GLASS, stroke: INK, "stroke-width": 1.2 }));
    art.appendChild(svg("path", { d: "M90 25h18q3 0 5 2l9 10H90z", fill: GLASS, stroke: INK, "stroke-width": 1.2 }));
    art.appendChild(svg("path", { d: "M88 39v21", stroke: INK, "stroke-opacity": 0.35, "stroke-width": 1.2 }));
    art.appendChild(svg("rect", { x: 140, y: 45, width: 6, height: 4, rx: 1, fill: "#F3E3A1" }));
    art.appendChild(wheel(44, 64, 11));
    art.appendChild(wheel(120, 64, 11));
  } else if (v.type === "BIKE") {
    [38, 122].forEach(function (cx) {
      art.appendChild(svg("circle", { cx: cx, cy: 58, r: 15, fill: "none", stroke: "#202327", "stroke-width": 5 }));
      art.appendChild(svg("circle", { cx: cx, cy: 58, r: 3, fill: "#A9B0B8" }));
    });
    art.appendChild(svg("path", { d: "M38 58 62 40h34l26 18", fill: "none", stroke: INK, "stroke-width": 3, "stroke-linejoin": "round" }));
    art.appendChild(svg("rect", { x: 62, y: 42, width: 26, height: 15, rx: 3, fill: "#4A4F55" }));
    art.appendChild(svg("path", { d: "M70 58h32", stroke: "#8A9199", "stroke-width": 3, "stroke-linecap": "round" }));
    art.appendChild(svg("path", { d: "M58 39q4-11 22-11l17 3-2 9H60z", fill: paint, stroke: INK, "stroke-width": 1.4 }));
    art.appendChild(svg("path", { d: "M92 30h24q4 0 2 4H95z", fill: INK }));
    art.appendChild(svg("path", { d: "M122 58 108 22", stroke: INK, "stroke-width": 3.5, "stroke-linecap": "round" }));
    art.appendChild(svg("path", { d: "M103 20l11-2", stroke: INK, "stroke-width": 3, "stroke-linecap": "round" }));
    art.appendChild(svg("circle", { cx: 113, cy: 29, r: 3.5, fill: "#F3E3A1", stroke: INK, "stroke-width": 1 }));
  } else {
    art.appendChild(svg("rect", { x: 10, y: 16, width: 92, height: 42, rx: 2, fill: "#E7E1D3", stroke: INK, "stroke-width": 1.6 }));
    [33, 56, 79].forEach(function (x) {
      art.appendChild(svg("path", { d: "M" + x + " 16v42", stroke: INK, "stroke-opacity": 0.22, "stroke-width": 1.2 }));
    });
    art.appendChild(svg("path", { d: "M104 28h24q5 0 8 5l12 17v10H104z", fill: paint, stroke: INK, "stroke-width": 1.6 }));
    art.appendChild(svg("path", { d: "M110 33h17l9 13h-26z", fill: GLASS, stroke: INK, "stroke-width": 1.2 }));
    art.appendChild(svg("rect", { x: 8, y: 58, width: 142, height: 5, fill: INK }));
    art.appendChild(wheel(32, 66, 9));
    art.appendChild(wheel(54, 66, 9));
    art.appendChild(wheel(128, 66, 9));
  }
  return art;
}

function media(v, large) {
  var badge = null;
  if (v.status === "Rented") { badge = el("span", { className: "media-badge", text: "Out on rent" }); }
  else if (v.status === "Maintenance") { badge = el("span", { className: "media-badge", text: "In maintenance" }); }
  return el("div", { className: "media" + (large ? " media--large" : "") }, vehicleArt(v), badge, plate(v.id));
}

// ================= Panels and pages =================

function currentPanel() { return state.role === "ADMIN" ? "admin" : "user"; }

function allowedViews() {
  return PANEL_VIEWS[state.role].filter(function (name) { return roleCan(VIEW_PERMISSION[name]); });
}

function applyPanels() {
  document.body.setAttribute("data-role", state.role);
  $all("[data-panel]:not(.view)").forEach(function (node) {
    node.hidden = node.getAttribute("data-panel") !== currentPanel();
  });
  // Admin links the role may not use are hidden (the server would refuse them anyway).
  $all(".admin-nav a").forEach(function (link) {
    link.hidden = !roleCan(VIEW_PERMISSION[link.getAttribute("data-nav")]);
  });
  $("#mode-switch").textContent = state.role === "ADMIN" ? "Switch to user mode" : "Switch to admin";
  $("#brand-link").setAttribute("href", "#" + allowedViews()[0]);
}

var currentView = null;

function showView(name, moveFocus) {
  var allowed = allowedViews();
  if (allowed.indexOf(name) < 0) { name = allowed[0]; }
  currentView = name;
  $all(".view").forEach(function (view) { view.hidden = view.getAttribute("data-view") !== name; });
  $all("[data-nav]").forEach(function (link) {
    if (link.getAttribute("data-nav") === name) { link.setAttribute("aria-current", "page"); }
    else { link.removeAttribute("aria-current"); }
  });
  if (moveFocus) {
    var heading = $(".view[data-view='" + name + "'] h1");
    heading.setAttribute("tabindex", "-1");
    heading.focus({ preventScroll: true });
    window.scrollTo(0, 0);
  }
  if (name === "returns") { quoteReturn(); }
}

window.addEventListener("hashchange", function () {
  showView(location.hash.slice(1), true);
  loadData();
});

$("#mode-switch").addEventListener("click", function () {
  state.role = state.role === "ADMIN" ? "USER" : "ADMIN";
  applyPanels();
  location.hash = allowedViews()[0];
  toast(state.role === "ADMIN"
    ? "Admin mode. You can now manage the fleet, returns and customers."
    : "User mode. You see the site as a customer does.");
});

function renderAll() {
  renderAvatar();
  if (state.role === "USER") {
    renderBrowse();
    renderTrips();
  } else {
    renderOverview();
    renderReturnForm();
    renderFleet();
    renderRentals();
    renderCustomers();
  }
}

// ================= User panel: browse =================

var CATEGORIES = [
  { key: "ALL", label: "All vehicles", test: function () { return true; },
    icon: [["path", "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"]] },
  { key: "CAR", label: "Cars", test: function (v) { return v.type === "CAR"; },
    icon: [["path", "M3.5 16v-4l2.5-5.5h12l2.5 5.5v4zM3.5 12h17M6.5 16v2.5M17.5 16v2.5"]] },
  { key: "BIKE", label: "Bikes", test: function (v) { return v.type === "BIKE"; },
    icon: [["circle", 5.5, 16, 3.5], ["circle", 18.5, 16, 3.5], ["path", "M5.5 16 9.5 9h5l4 7M13 6h3"]] },
  { key: "TRUCK", label: "Trucks", test: function (v) { return v.type === "TRUCK"; },
    icon: [["path", "M2 6h12v10H2zM14 9.5h4l3.5 3.5v3H14z"], ["circle", 6, 18, 2], ["circle", 17.5, 18, 2]] },
  { key: "EV", label: "Electric", test: function (v) { return v.electric; },
    icon: [["path", "M13 2 5 13.5h6L10 22l8-11.5h-6z"]] },
  { key: "LUXURY", label: "Luxury", test: function (v) { return v.segment === "LUXURY"; },
    icon: [["path", "M6.5 4h11l3.5 5-9 11L3 9zM3 9h18M9.5 4 12 9l2.5-5M12 9v11"]] }
];

function categoryIcon(parts) {
  var icon = svg("svg", { viewBox: "0 0 24 24", "aria-hidden": "true", focusable: "false" });
  parts.forEach(function (p) {
    if (p[0] === "path") { icon.appendChild(svg("path", { d: p[1] })); }
    else { icon.appendChild(svg("circle", { cx: p[1], cy: p[2], r: p[3] })); }
  });
  return icon;
}

function buildCategories() {
  var list = $("#category-list");
  CATEGORIES.forEach(function (c) {
    list.appendChild(el("button", { type: "button", className: "category", "data-key": c.key, "aria-pressed": "false",
      onclick: function () { filters.category = c.key; renderBrowse(); } },
      categoryIcon(c.icon), c.label));
  });
}

function categoryTest() {
  for (var i = 0; i < CATEGORIES.length; i++) { if (CATEGORIES[i].key === filters.category) { return CATEGORIES[i].test; } }
  return CATEGORIES[0].test;
}

// Does a vehicle pass the filters? (The price check can be skipped to draw the price histogram.)
function matches(v, skipPrice) {
  if (!categoryTest()(v)) { return false; }
  if (filters.text) {
    var haystack = (v.id + " " + v.name + " " + v.details).toLowerCase();
    if (haystack.indexOf(filters.text.toLowerCase()) < 0) { return false; }
  }
  if (filters.segments.length && filters.segments.indexOf(v.segment) < 0) { return false; }
  if (filters.readyOnly && !v.readyToRent) { return false; }
  if (!skipPrice) {
    if (filters.min !== "" && v.pricePerDay < Number(filters.min)) { return false; }
    if (filters.max !== "" && v.pricePerDay > Number(filters.max)) { return false; }
  }
  return true;
}

function sorted(list) {
  var copy = list.slice();
  copy.sort(function (a, b) {
    switch (filters.sort) {
      case "price-asc": return a.pricePerDay - b.pricePerDay || a.name.localeCompare(b.name);
      case "price-desc": return b.pricePerDay - a.pricePerDay || a.name.localeCompare(b.name);
      case "popular": return b.timesRented - a.timesRented || a.pricePerDay - b.pricePerDay;
      case "name": return a.name.localeCompare(b.name);
      default:   // recommended: ready first, then most rented, then cheapest
        return (b.readyToRent - a.readyToRent) || (b.timesRented - a.timesRented) || (a.pricePerDay - b.pricePerDay);
    }
  });
  return copy;
}

var cardCache = {};

function card(v) {
  var key = v.id + v.status + v.timesRented;
  if (cardCache[v.id] && cardCache[v.id].key === key) { return cardCache[v.id].node; }
  var node = el("article", { className: "card" + (v.readyToRent ? "" : " is-unavailable") },
    media(v, false),
    el("h2", { className: "card-title" },
      el("button", { type: "button", text: v.name, onclick: function () { openVehicle(v.id); } }),
      el("span", { className: "card-class", text: v.segmentLabel })),
    el("p", { className: "card-sub", text: TYPE_NAME[v.type] + ", " + niceDetails(v) }),
    el("p", { className: "card-price" }, el("strong", { text: money(v.pricePerDay) }), " a day"));
  cardCache[v.id] = { key: key, node: node };
  return node;
}

function activeFilterCount() {
  var n = filters.segments.length;
  if (filters.min !== "" || filters.max !== "") { n++; }
  return n;
}

function renderBrowse() {
  $all(".category").forEach(function (button) {
    button.setAttribute("aria-pressed", button.getAttribute("data-key") === filters.category ? "true" : "false");
  });
  var list = sorted(state.vehicles.filter(function (v) { return matches(v, false); }));
  var grid = $("#grid");
  grid.replaceChildren.apply(grid, list.map(card));
  var total = state.vehicles.length;
  $("#browse-title").textContent = list.length === total ? total + " vehicles to rent"
    : plural(list.length, "vehicle") + " of " + total;
  $("#grid-empty").hidden = list.length > 0;

  var count = activeFilterCount();
  $("#filters-count").textContent = String(count);
  $("#filters-count").hidden = count === 0;
  syncFilterControls();
  if ($("#filters-dialog").open) { renderFilterSheet(); }
}

// Keeps every filter control showing the same values (search pill, filter sheet, toggles).
function syncFilterControls() {
  if (document.activeElement !== $("#f-text")) { $("#f-text").value = filters.text; }
  var quick = $("#f-segment-quick");
  quick.value = filters.segments.length === 1 ? filters.segments[0] : (filters.segments.length > 1 ? "MULTI" : "");
  if (document.activeElement !== $("#f-max-quick")) { $("#f-max-quick").value = filters.max; }
  if (document.activeElement !== $("#f-min")) { $("#f-min").value = filters.min; }
  if (document.activeElement !== $("#f-max")) { $("#f-max").value = filters.max; }
  $("#f-ready").checked = filters.readyOnly;
  $("#f-sort").value = filters.sort;
  $all("#class-options input").forEach(function (box) { box.checked = filters.segments.indexOf(box.value) >= 0; });
}

$("#searchpill").addEventListener("submit", function (event) {
  event.preventDefault();
  if (currentView !== "browse") { location.hash = "browse"; }
  $("#grid").scrollIntoView({ behavior: "smooth", block: "start" });
});
$("#f-text").addEventListener("input", function (e) { filters.text = e.target.value.trim(); goBrowse(); });
$("#f-segment-quick").addEventListener("change", function (e) { filters.segments = e.target.value ? [e.target.value] : []; goBrowse(); });
$("#f-max-quick").addEventListener("input", function (e) { filters.max = e.target.value; goBrowse(); });
$("#f-min").addEventListener("input", function (e) { filters.min = e.target.value; renderBrowse(); });
$("#f-max").addEventListener("input", function (e) { filters.max = e.target.value; renderBrowse(); });
$("#f-ready").addEventListener("change", function (e) { filters.readyOnly = e.target.checked; renderBrowse(); });
$("#f-sort").addEventListener("change", function (e) { filters.sort = e.target.value; renderBrowse(); });

function goBrowse() {
  if (currentView !== "browse") { location.hash = "browse"; }
  renderBrowse();
}

function clearFilters() {
  filters.category = "ALL"; filters.text = ""; filters.segments = []; filters.min = ""; filters.max = ""; filters.readyOnly = false;
  renderBrowse();
}
$("#clear-filters").addEventListener("click", clearFilters);
$("#filters-clear").addEventListener("click", clearFilters);

// ---- Filter sheet: price histogram + classes ----

function buildClassOptions() {
  var quick = $("#f-segment-quick");
  var box = $("#class-options");
  var newSegment = $("#new-segment");
  var fleetSegment = $("#fleet-segment");
  state.config.segments.forEach(function (s) {
    quick.appendChild(new Option(s.label, s.name));
    newSegment.appendChild(new Option(s.label + " (" + s.ratePercent + "% of standard rate)", s.name));
    fleetSegment.appendChild(new Option(s.label, s.name));
    var note = s.ratePercent === 100 ? "The standard daily rate" : s.ratePercent + "% of the standard rate";
    box.appendChild(el("label", { className: "class-option" },
      el("input", { type: "checkbox", value: s.name, onchange: function (e) {
        var i = filters.segments.indexOf(s.name);
        if (e.target.checked && i < 0) { filters.segments.push(s.name); }
        if (!e.target.checked && i >= 0) { filters.segments.splice(i, 1); }
        renderBrowse();
      } }),
      el("span", null, el("strong", { text: s.label }), el("small", { text: note }))));
  });
  var several = new Option("Several classes", "MULTI");
  several.disabled = true;
  several.hidden = true;
  quick.appendChild(several);
}

function renderFilterSheet() {
  var step = 250;
  var prices = state.vehicles.filter(function (v) { return matches(v, true); }).map(function (v) { return v.pricePerDay; });
  var top = 0;
  state.vehicles.forEach(function (v) { if (v.pricePerDay > top) { top = v.pricePerDay; } });
  var bins = Math.ceil((top + 1) / step);
  var counts = [];
  for (var i = 0; i < bins; i++) { counts.push(0); }
  prices.forEach(function (p) { counts[Math.min(bins - 1, Math.floor(p / step))]++; });
  var most = Math.max.apply(null, counts.concat([1]));
  var min = filters.min === "" ? 0 : Number(filters.min);
  var max = filters.max === "" ? Infinity : Number(filters.max);
  var hist = $("#histogram");
  hist.replaceChildren.apply(hist, counts.map(function (n, b) {
    var from = b * step;
    var inside = from + step > min && from <= max;
    return el("span", { className: inside ? "" : "is-out", style: "height:" + (n / most) * 100 + "%" });
  }));
  $("#f-min").placeholder = "0";
  $("#f-max").placeholder = String(Math.ceil(top / 100) * 100);
  var shown = state.vehicles.filter(function (v) { return matches(v, false); }).length;
  $("#filters-apply").textContent = "Show " + plural(shown, "vehicle");
}

$("#filters-btn").addEventListener("click", function () {
  renderFilterSheet();
  syncFilterControls();
  $("#filters-dialog").showModal();
});
$("#filters-apply").addEventListener("click", function () { $("#filters-dialog").close(); });

// ================= Vehicle details and booking =================

var openVehicleId = null;

function rulesFor(v) {
  var c = state.config;
  var rules = [];
  if (v.type === "CAR") {
    if (/^7 seats/.test(v.details)) { rules.push("7-seater: the price includes " + money(c.sevenSeaterExtra) + " a day for the third row."); }
    if (v.electric) { rules.push("Electric: " + Number(c.evDiscountPercent) + "% off the rent."); }
    rules.push("Insurance is optional at " + money(c.carInsurance) + " a day.");
  } else if (v.type === "BIKE") {
    rules.push("Book " + c.bikeLongDays + " days or more and get " + Number(c.bikeLongDiscountPercent) + "% off the rent.");
    rules.push("A helmet costs " + money(c.helmet) + " a day.");
  } else {
    rules.push("Insurance is required: " + money(c.truckInsurance) + " a day.");
    rules.push(money(c.truckPerKm) + " per km is added when you return it.");
    if (parseFloat(v.details) > Number(c.heavyLimit)) {
      rules.push("Over " + Number(c.heavyLimit) + " tonnes: the price includes " + money(c.heavyExtra) + " a day for heavy loads.");
    }
  }
  rules.push("Late return: " + money(v.latePenaltyPerDay) + " for each extra day.");
  rules.push("Silver and Gold members get money off the bill, then " + Number(c.gstPercent) + "% GST is added.");
  rules.push("Pick up: " + v.location + ".");
  return rules;
}

function openVehicle(id) {
  var v = vehicleById(id);
  if (!v) { return; }
  openVehicleId = id;
  $("#vd-media").replaceWith(Object.assign(media(v, true), { id: "vd-media" }));
  $("#vd-title").textContent = v.name;
  $("#vd-sub").textContent = v.segmentLabel + " " + TYPE_NAME[v.type].toLowerCase() + ", " + niceDetails(v);
  var rules = $("#vd-rules");
  rules.replaceChildren.apply(rules, rulesFor(v).map(function (text) { return el("li", { text: text }); }));
  var price = $("#vd-price");
  price.replaceChildren(el("strong", { text: money(v.pricePerDay) }), " a day");

  var form = $("#reserve-form");
  form.reset();
  form.elements.days.value = "3";
  showFieldsFor(form, v.type);
  $("#reserve-msg").textContent = "";
  $("#reserve-note").textContent = v.type === "TRUCK"
    ? "Nothing is charged now. Km are added to the bill when you return the truck."
    : "Nothing is charged now. The final bill is worked out when you return the vehicle.";
  updateReserveButton(v);
  billMessage($("#vd-bill"), "Working out the price...");
  quoteVehicle();
  var dialog = $("#vehicle-dialog");
  if (!dialog.open) { dialog.showModal(); }
  dialog.scrollTop = 0;
}

function updateReserveButton(v) {
  var button = $("#reserve-btn");
  button.disabled = false;
  if (v.status === "Rented") { button.textContent = "Out on rent right now"; button.disabled = true; }
  else if (v.status === "Maintenance") { button.textContent = "In maintenance"; button.disabled = true; }
  else if (!state.me) { button.textContent = "Choose your profile to reserve"; }
  else { button.textContent = "Reserve"; }
}

// Shows only the fields for this vehicle type (insurance for cars, helmet for bikes).
function showFieldsFor(form, type) {
  $all("[data-for]", form).forEach(function (node) {
    var show = node.getAttribute("data-for") === type;
    node.hidden = !show;
    var input = $("input", node);
    if (!show && input && input.type === "checkbox") { input.checked = false; }
  });
}

$all(".stepper button").forEach(function (button) {
  button.addEventListener("click", function () {
    var input = $("input", button.parentNode);
    var next = (parseInt(input.value, 10) || 1) + Number(button.getAttribute("data-step"));
    input.value = String(Math.min(60, Math.max(1, next)));
    quoteVehicle();
  });
});

var quoteVehicle = quoter($("#vd-bill"), function () {
  if (!openVehicleId) { return null; }
  if (!state.me) {
    billMessage($("#vd-bill"), "Choose your profile to see your price, including any member discount.");
    return null;
  }
  var f = formFields($("#reserve-form"));
  return { vehicleId: openVehicleId, daysBooked: f.days, insurance: f.insurance || "", helmet: f.helmet || "" };
});
$("#reserve-form").addEventListener("input", quoteVehicle);

$("#reserve-form").addEventListener("submit", function (event) {
  event.preventDefault();
  if (!state.me) { openProfile(); return; }
  var f = formFields(event.target);
  var button = $("#reserve-btn");
  button.disabled = true;
  api("/api/rent", { vehicleId: openVehicleId, days: f.days, insurance: f.insurance || "", helmet: f.helmet || "" })
    .then(function (r) {
      say($("#reserve-msg"), "Reserved for " + plural(r.daysBooked, "day") + ". It is waiting for you in Your trips.", false);
      button.textContent = "Reserved";
      toast("Reserved " + r.vehicleName + " (" + r.vehicleId + ").");
      return loadData();
    }, function (error) {
      say($("#reserve-msg"), error.message, true);
      button.disabled = false;
    });
});

// ================= Profile (user mode) =================

function renderAvatar() {
  var c = state.me ? state.me.customer : null;
  $("#avatar").textContent = c ? initials(c.name) : "?";
  $("#avatar-name").textContent = c ? c.name.split(" ")[0] : "Guest";
  $("#profile-btn").setAttribute("aria-label", c ? "Profile: " + c.name : "Choose a profile");
}

function tierLine(c) {
  if (c.tier === "GOLD") { return "Gold member, " + c.discountPercent + "% off every trip. This is the top tier."; }
  var next = c.tier === "SILVER" ? "Gold" : "Silver";
  var now = c.tier === "REGULAR" ? "Regular member" : "Silver member, " + c.discountPercent + "% off every trip";
  return now + ". " + plural(c.rentalsToNextTier, "more trip") + " to reach " + next + ".";
}

function tierProgress(c) {
  if (c.tier === "GOLD") { return null; }
  var target = c.tier === "SILVER" ? state.config.goldAt : state.config.silverAt;
  var pct = Math.min(100, (c.completedRentals / target) * 100);
  return el("div", { className: "progress-track", "aria-hidden": "true" },
    el("div", { className: "progress-fill", style: "width:" + pct + "%" }));
}

function openProfile() {
  var box = $("#profile-current");
  var c = state.me ? state.me.customer : null;
  if (c) {
    box.replaceChildren(el("div", { className: "profile-card" },
      el("span", { className: "avatar", "aria-hidden": "true", text: initials(c.name) }),
      el("div", null, el("strong", { text: c.name }), el("p", { text: c.id + ", phone " + c.phone }), el("p", { text: tierLine(c) }))));
  } else {
    box.replaceChildren(el("p", { className: "note", text: "You are browsing as a guest. Choose a profile or sign up to reserve." }));
  }
  $all("#profile-dialog .form-msg").forEach(function (m) { m.textContent = ""; });
  $("#profile-dialog").showModal();
}
$("#profile-btn").addEventListener("click", openProfile);

function useCustomer(id) {
  state.customerId = id;
  localStorage.setItem("gaadigo-customer", id);
  return loadData().then(function () {
    if (openVehicleId && $("#vehicle-dialog").open) { updateReserveButton(vehicleById(openVehicleId)); quoteVehicle(); }
  });
}

$("#switch-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var msg = $(".form-msg", event.target);
  var id = event.target.elements.customerId.value.trim().toUpperCase();
  if (!id) { say(msg, "Type a customer ID such as CUST-503.", true); return; }
  api("/api/me", null, id).then(function (me) {
    event.target.reset();
    $("#profile-dialog").close();
    toast("You are now " + me.customer.name + ".");
    return useCustomer(me.customer.id);
  }, function () { say(msg, "No customer has the ID " + id + ".", true); });
});

$("#signup-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  api("/api/customers", formFields(form)).then(function (c) {
    form.reset();
    $("#profile-dialog").close();
    toast("Welcome, " + c.name + ". Your customer ID is " + c.id + ".");
    return useCustomer(c.id);
  }, function (error) { say(msg, error.message, true); });
});

// ================= Trips (user mode) =================

function renderTrips() {
  var body = $("#trips-body");
  if (!state.me) {
    body.replaceChildren(el("div", { className: "empty" },
      el("h2", { text: "Choose a profile to see your trips" }),
      el("p", { text: "There is no login in this demo. Pick a customer ID or sign up." }),
      el("button", { type: "button", className: "btn", text: "Choose profile", onclick: openProfile })));
    return;
  }
  var c = state.me.customer;
  var active = state.me.rentals.filter(function (r) { return !r.returned; });
  var past = state.me.rentals.filter(function (r) { return r.returned; }).reverse();
  var parts = [el("div", { className: "tier-card" },
    el("strong", { text: c.name }), el("span", { text: tierLine(c) }), tierProgress(c))];

  if (active.length === 0 && past.length === 0) {
    parts.push(el("div", { className: "empty" },
      el("h2", { text: "No trips yet" }),
      el("p", { text: "When you reserve a vehicle, it shows up here." }),
      el("a", { className: "btn", href: "#browse", text: "Find a vehicle" })));
  }
  if (active.length) {
    parts.push(el("h2", { text: "Out with you now" }));
    var now = el("ul", { className: "trip-list" });
    parts.push(now);
    active.forEach(function (r) {
      var v = vehicleById(r.vehicleId);
      var extras = [];
      if (r.insurance) { extras.push("insurance"); }
      if (r.helmet) { extras.push("helmet"); }
      now.appendChild(el("li", { className: "trip" },
        v ? media(v, false) : el("span"),
        el("div", null, el("h3", { text: r.vehicleName }),
          el("p", { text: "Booked for " + plural(r.daysBooked, "day") + (extras.length ? ", with " + extras.join(" and ") : "") + "." }),
          el("p", { text: "Bring it back to the GaadiGo counter. Staff close the trip and print your invoice." }))));
    });
  }
  if (past.length) {
    parts.push(el("h2", { text: "Past trips" }));
    var list = el("ul", { className: "trip-list" });
    past.forEach(function (r) {
      var v = vehicleById(r.vehicleId);
      list.appendChild(el("li", { className: "trip" },
        v ? media(v, false) : el("span"),
        el("div", null, el("h3", { text: r.vehicleName }),
          el("p", { text: r.invoice + ", " + plural(r.daysUsed, "day") + " used of " + r.daysBooked + " booked" })),
        el("div", { className: "trip-end" }, el("strong", { text: money(r.total) }), invoiceButton(r.invoice))));
    });
    parts.push(list);
  }
  var wrap = el("div", { className: "trips" });
  parts.forEach(function (p) { if (p) { wrap.appendChild(p); } });
  body.replaceChildren(wrap);
}

// ================= The bill (shared) =================

function billMessage(target, text, isError) {
  target.replaceChildren(el("p", { className: "bill-wait" + (isError ? " is-error" : ""), text: text }));
}

function billLine(label, note, amount, extraClass) {
  return el("div", { className: extraClass || "" },
    el("dt", null, label, note ? el("small", { text: note }) : null),
    el("dd", { text: amount }));
}

function renderBill(target, r) {
  var lines = el("dl", { className: "bill-lines" });
  var rentNote = plural(r.daysUsed, "day") + (r.km > 0 ? ", " + r.km + " km" : "");
  lines.appendChild(billLine("Rent", rentNote, money(r.rent)));
  if (r.helmetCharge > 0) { lines.appendChild(billLine("Helmet", plural(r.daysUsed, "day"), money(r.helmetCharge))); }
  if (r.latePenalty > 0) {
    lines.appendChild(billLine("Late penalty", plural(r.daysUsed - r.daysBooked, "extra day"), money(r.latePenalty), "is-late"));
  }
  if (r.insuranceAmount > 0) {
    lines.appendChild(billLine("Insurance", r.vehicleType === "TRUCK" ? "Required for trucks" : null, money(r.insuranceAmount)));
  }
  lines.appendChild(billLine("Subtotal", null, money(r.subtotal), "is-sum"));
  var tierNote = r.discountPercent > 0 ? titleCase(r.tier) + " member, " + r.discountPercent + "% off" : "Regular members get no discount";
  lines.appendChild(billLine("Member discount", tierNote, (r.discount > 0 ? "− " : "") + money(r.discount)));
  lines.appendChild(billLine("GST", Number(state.config.gstPercent) + "% on " + money(r.afterDiscount), money(r.gst)));
  target.replaceChildren(lines,
    el("div", { className: "bill-total" }, el("span", { text: "Total" }), el("span", { text: money(r.total) })));
}

// Waits until typing pauses, then asks the server for a quote. Old answers are ignored.
function quoter(target, buildFields) {
  var timer = null;
  var ticket = 0;
  return function () {
    clearTimeout(timer);
    timer = setTimeout(function () {
      var fields = buildFields();
      if (!fields) { return; }
      ticket++;
      var mine = ticket;
      api("/api/quote", fields).then(function (r) {
        if (mine === ticket) { renderBill(target, r); }
      }, function (error) {
        if (mine === ticket) { billMessage(target, error.message, true); }
      });
    }, 180);
  };
}

// ================= Admin: overview =================

function activeRentalFor(vehicleId) {
  for (var i = 0; i < state.rentals.length; i++) {
    var r = state.rentals[i];
    if (!r.returned && r.vehicleId === vehicleId) { return r; }
  }
  return null;
}

function renderOverview() {
  var s = state.summary;
  if (!s) { return; }
  var most = s.mostRented ? " Most rented: " + s.mostRented.name + " (" + plural(s.mostRented.timesRented, "rental") + ")." : "";
  $("#overview-line").textContent = s.vehicles + " vehicles and " + s.customers + " customers." + most;
  var kpis = $("#kpis");
  kpis.replaceChildren.apply(kpis, [
    ["Revenue (incl. GST)", money(s.revenue)],
    ["Rentals", String(s.rentals)],
    ["Out on rent", String(s.activeRentals)],
    ["Ready to rent", String(s.available)],
    ["In maintenance", String(s.inMaintenance)]
  ].map(function (pair) { return el("div", null, el("dt", { text: pair[0] }), el("dd", { text: pair[1] })); }));

  var out = $("#out-body");
  var active = state.rentals.filter(function (r) { return !r.returned; });
  out.replaceChildren.apply(out, active.length ? active.map(function (r) {
    return el("tr", null,
      el("td", null, plate(r.vehicleId)),
      el("td", { text: r.vehicleName }),
      el("td", { text: r.customerName }),
      el("td", { className: "num", text: plural(r.daysBooked, "day") }),
      el("td", null, el("button", { type: "button", className: "btn btn--small btn--outline", text: "Return",
        onclick: function () { pendingReturn = r.vehicleId; location.hash = "returns"; } })));
  }) : [el("tr", null, el("td", { colspan: "5", text: "Nothing is out on rent." }))]);

  var bars = $("#type-bars");
  var max = 0;
  s.byType.forEach(function (t) { if (t.revenue > max) { max = t.revenue; } });
  bars.replaceChildren.apply(bars, s.byType.map(function (t) {
    var share = max > 0 ? (t.revenue / max) * 100 : 0;
    return el("div", null,
      el("div", { className: "bar-label" }, el("span", { text: TYPE_PLURAL[t.type] }), el("span", { text: money(t.revenue) })),
      el("div", { className: "bar-track", "aria-hidden": "true" }, el("div", { className: "bar-fill", style: "width:" + share + "%" })),
      el("div", { className: "bar-sub", text: plural(t.vehicles, "vehicle") + ", " + plural(t.rentals, "rental") }));
  }));

  var tiers = $("#tier-list");
  tiers.replaceChildren.apply(tiers, s.byTier.map(function (t) {
    return el("li", null, el("span", { text: titleCase(t.tier) + " (" + t.discountPercent + "% off)" }),
      el("span", { text: plural(t.customers, "customer") }));
  }));
}

// ================= Admin: returns =================

var pendingReturn = null;

var quoteReturn = quoter($("#return-bill"), function () {
  var r = activeRentalFor($("#return-vehicle").value);
  if (!r) { billMessage($("#return-bill"), "Choose a vehicle to see its bill."); return null; }
  var f = formFields($("#return-form"));
  return { customerId: r.customerId, vehicleId: r.vehicleId, daysBooked: r.daysBooked, daysUsed: f.daysUsed,
           km: f.km || "0", insurance: r.insurance ? "true" : "", helmet: r.helmet ? "true" : "" };
});

function renderReturnForm() {
  var active = state.rentals.filter(function (r) { return !r.returned; });
  $("#return-empty").hidden = active.length > 0;
  $("#return-split").hidden = active.length === 0;
  var select = $("#return-vehicle");
  var before = select.value;
  select.replaceChildren.apply(select, active.map(function (r) {
    return new Option(r.vehicleId + ", " + r.vehicleName + " (" + r.customerName + ")", r.vehicleId);
  }));
  if (pendingReturn && activeRentalFor(pendingReturn)) { select.value = pendingReturn; }
  else if (before && activeRentalFor(before)) { select.value = before; }
  pendingReturn = null;
  updateReturnFields(select.value !== before);
}

function updateReturnFields(resetDays) {
  var form = $("#return-form");
  var r = activeRentalFor($("#return-vehicle").value);
  showFieldsFor(form, r ? r.vehicleType : "");
  if (r) {
    var extras = [];
    if (r.insurance) { extras.push("insurance"); }
    if (r.helmet) { extras.push("helmet"); }
    $("#return-info").textContent = "Rented by " + r.customerName + ", booked for " + plural(r.daysBooked, "day")
      + (extras.length ? ", with " + extras.join(" and ") : "") + ".";
    if (resetDays || !form.elements.daysUsed.value) { form.elements.daysUsed.value = r.daysBooked; }
  } else {
    $("#return-info").textContent = "";
  }
  quoteReturn();
}

$("#return-vehicle").addEventListener("change", function () { updateReturnFields(true); });
$("#return-form").addEventListener("input", quoteReturn);

$("#return-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  var f = formFields(form);
  var button = $("button[type=submit]", form);
  button.disabled = true;
  api("/api/return", { vehicleId: f.vehicleId || "", daysUsed: f.daysUsed, km: f.km || "0" })
    .then(function (result) {
      say(msg, "Returned " + result.rental.vehicleId + ". Invoice " + result.rental.invoice + " saved.", false);
      form.elements.daysUsed.value = "";
      form.elements.km.value = "0";
      showInvoice(result, true);
      return loadData();
    }, function (error) { say(msg, error.message, true); })
    .then(function () { button.disabled = false; });
});

// ================= Admin: fleet =================

function setMaintenance(vehicleId, on) {
  api("/api/maintenance", { vehicleId: vehicleId, on: on ? "true" : "false" })
    .then(function (v) {
      say($("#fleet-msg"), v.id + " " + v.name + (on ? " is in maintenance." : " is back in service."), false);
      return loadData();
    }, function (error) { say($("#fleet-msg"), error.message, true); });
}

function renderFleet() {
  var text = $("#fleet-text").value.trim().toLowerCase();
  var type = $("#fleet-type").value;
  var segment = $("#fleet-segment").value;
  var status = $("#fleet-status").value;
  var list = state.vehicles.filter(function (v) {
    return (!text || (v.id + " " + v.name).toLowerCase().indexOf(text) >= 0)
      && (!type || v.type === type) && (!segment || v.segment === segment) && (!status || v.status === status);
  });
  $("#fleet-line").textContent = "Showing " + list.length + " of " + plural(state.vehicles.length, "vehicle")
    + ". Send a vehicle to maintenance to stop it being rented.";
  var body = $("#fleet-body");
  body.replaceChildren.apply(body, list.map(function (v) {
    var action = null;
    if (v.status === "Available") {
      action = el("button", { type: "button", className: "btn btn--small btn--outline", text: "Send to maintenance",
        onclick: function () { setMaintenance(v.id, true); } });
    } else if (v.status === "Maintenance") {
      action = el("button", { type: "button", className: "btn btn--small", text: "Back in service",
        onclick: function () { setMaintenance(v.id, false); } });
    }
    return el("tr", null,
      el("td", null, plate(v.id)),
      el("td", { text: v.name }),
      el("td", { text: v.segmentLabel }),
      el("td", { text: niceDetails(v) }),
      el("td", { className: "num", text: money(v.pricePerDay) }),
      el("td", { className: "num", text: String(v.timesRented) }),
      el("td", null, el("span", { className: "status status--" + v.status, text: v.status === "Rented" ? "Out on rent" : v.status })),
      el("td", null, action));
  }));
}

["#fleet-text", "#fleet-type", "#fleet-segment", "#fleet-status"].forEach(function (id) {
  $(id).addEventListener("input", renderFleet);
});

function updateNewVehicleFields() {
  var type = $("#new-type").value;
  $all("[data-new]").forEach(function (node) { node.hidden = node.getAttribute("data-new") !== type; });
}
$("#new-type").addEventListener("change", updateNewVehicleFields);
updateNewVehicleFields();

$("#vehicle-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  api("/api/vehicles", formFields(form)).then(function (v) {
    say(msg, "Added " + v.id + " " + v.name + " at " + money(v.pricePerDay) + " a day. It is ready to rent.", false);
    form.elements.brand.value = "";
    form.elements.model.value = "";
    return loadData();
  }, function (error) { say(msg, error.message, true); });
});

// ================= Admin: rentals =================

function invoiceButton(invoiceId) {
  return el("button", { type: "button", className: "btn btn--small btn--outline", text: "View invoice",
    "aria-label": "View invoice " + invoiceId, onclick: function () { openInvoice(invoiceId); } });
}

function renderRentals() {
  var show = $("#rental-state").value;
  var list = state.rentals.filter(function (r) {
    return show === "ALL" || (show === "ACTIVE" && !r.returned) || (show === "RETURNED" && r.returned);
  }).reverse();
  var body = $("#rental-body");
  body.replaceChildren.apply(body, list.map(function (r) {
    var days = r.returned ? r.daysUsed + " used of " + r.daysBooked : r.daysBooked + " booked";
    return el("tr", null,
      el("td", { text: r.returned ? r.invoice : "Out on rent" }),
      el("td", { text: r.customerName }),
      el("td", null, plate(r.vehicleId)),
      el("td", { text: r.vehicleName }),
      el("td", { className: "num", text: days }),
      el("td", { className: "num", text: r.returned ? money(r.total) : "Not billed yet" }),
      el("td", null, r.returned ? invoiceButton(r.invoice) : null));
  }));
}
$("#rental-state").addEventListener("change", renderRentals);

// ================= Admin: customers =================

var selectedCustomer = null;

function renderCustomers() {
  $("#tier-rule").textContent = "Customers move to Silver after " + state.config.silverAt + " completed rentals and to Gold after "
    + state.config.goldAt + ". The discount comes off the subtotal before GST.";
  var body = $("#customer-body");
  body.replaceChildren.apply(body, state.customers.map(function (c) {
    return el("tr", { className: c.id === selectedCustomer ? "is-selected" : "" },
      el("td", { text: c.id }),
      el("td", { text: c.name }),
      el("td", { text: c.phone }),
      el("td", { text: titleCase(c.tier) + (c.discountPercent ? " (" + c.discountPercent + "% off)" : "") }),
      el("td", { className: "num", text: String(c.completedRentals) }),
      el("td", null, el("button", { type: "button", className: "btn btn--small btn--outline", text: "View",
        "aria-label": "View " + c.name, onclick: function () { selectedCustomer = c.id; renderCustomers(); $("#customer-profile").focus(); } })));
  }));
  renderCustomerProfile();
}

function renderCustomerProfile() {
  var box = $("#customer-profile");
  var c = null;
  state.customers.forEach(function (x) { if (x.id === selectedCustomer) { c = x; } });
  if (!c) { box.hidden = true; return; }
  box.hidden = false;
  box.setAttribute("tabindex", "-1");
  var mine = state.rentals.filter(function (r) { return r.customerId === c.id; });
  var list = el("ul", { className: "history" });
  mine.forEach(function (r) {
    list.appendChild(el("li", null, plate(r.vehicleId), r.vehicleName,
      el("span", { className: "amount", text: r.returned ? money(r.total) : "Out on rent" }),
      r.returned ? invoiceButton(r.invoice) : null));
  });
  box.replaceChildren(el("h2", { text: c.name }),
    el("p", { className: "profile-meta", text: c.id + ", phone " + c.phone }),
    el("p", { text: tierLine(c) }), tierProgress(c),
    mine.length ? list : el("p", { className: "note", text: "No rentals in this session yet." }));
}

$("#customer-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  api("/api/customers", formFields(form)).then(function (c) {
    say(msg, "Registered " + c.name + " as " + c.id + ".", false);
    form.reset();
    selectedCustomer = c.id;
    return loadData();
  }, function (error) { say(msg, error.message, true); });
});

// ================= Admin: access (RBAC table) =================

function renderAccess() {
  var a = state.access;
  var tick = function () {
    return svg("svg", { viewBox: "0 0 24 24", "aria-hidden": "true", focusable: "false" }, svg("path", { d: "M5 12.5 10 17.5 19 7" }));
  };
  var head = el("tr", null, el("th", { scope: "col", text: "Permission" }));
  a.roles.forEach(function (role) { head.appendChild(el("th", { scope: "col", className: "role", text: role.label })); });
  var rows = a.permissions.map(function (p) {
    var row = el("tr", null, el("th", { scope: "row", className: "perm" }, p.description));
    a.roles.forEach(function (role) {
      var yes = role.permissions.indexOf(p.name) >= 0;
      row.appendChild(yes
        ? el("td", { className: "yes" }, tick(), el("span", { className: "sr-only", text: "Allowed" }))
        : el("td", { className: "no" }, el("span", { "aria-hidden": "true", text: "–" }), el("span", { className: "sr-only", text: "Not allowed" })));
    });
    return row;
  });
  var table = $("#access-table");
  table.replaceChildren(el("thead", null, head), el("tbody", null));
  rows.forEach(function (r) { table.tBodies[0].appendChild(r); });
}

// ================= Invoice dialog =================

function showInvoice(result, fresh) {
  $("#invoice-title").textContent = "Invoice " + result.rental.invoice;
  $("#invoice-text").textContent = result.text;
  $("#invoice-saved").textContent = fresh ? "Saved as invoices/" + result.rental.invoice + ".txt in the project folder." : "";
  var upgrade = $("#upgrade");
  if (result.upgradedTo) {
    var pct = { SILVER: 5, GOLD: 10 }[result.upgradedTo];
    upgrade.textContent = result.rental.customerName + " is now a " + titleCase(result.upgradedTo)
      + " member and gets " + pct + "% off future rentals.";
    upgrade.hidden = false;
  } else {
    upgrade.hidden = true;
  }
  var dialog = $("#invoice-dialog");
  if (!dialog.open) { dialog.showModal(); }
}

function openInvoice(invoiceId) {
  api("/api/invoice?id=" + encodeURIComponent(invoiceId)).then(function (result) {
    showInvoice(result, false);
  }, function (error) { toast(error.message, true); });
}
$("#invoice-print").addEventListener("click", function () { window.print(); });

// Close buttons, and clicking the dark area outside a dialog, close it.
$all("dialog").forEach(function (dialog) {
  dialog.addEventListener("click", function (event) {
    if (event.target.closest("[data-close]")) { dialog.close(); return; }
    if (event.target === dialog) {
      var box = dialog.getBoundingClientRect();
      var inside = event.clientX >= box.left && event.clientX <= box.right && event.clientY >= box.top && event.clientY <= box.bottom;
      if (!inside) { dialog.close(); }
    }
  });
});

// ================= Start =================

Promise.all([api("/api/config"), api("/api/access")]).then(function (results) {
  state.config = results[0];
  state.access = results[1];
  $all("[data-price]").forEach(function (node) {
    node.textContent = "(" + money(state.config[node.getAttribute("data-price")]) + " a day)";
  });
  buildCategories();
  buildClassOptions();
  renderAccess();
  applyPanels();
  showView(location.hash.slice(1), false);
  return loadData();
}).catch(function () { /* the offline banner says what to do */ });
