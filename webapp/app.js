// GaadiGo web app: plain JavaScript, no libraries.
// Every number on the page comes from the Java server (/api/...); this file only shows it.
// User-typed text is always put on the page with textContent, never as HTML.
"use strict";

var state = { config: null, vehicles: [], customers: [], rentals: [], summary: null };
var pendingVehicle = { rent: null, ret: null };

// ---------------- Small helpers ----------------

function $(selector, root) { return (root || document).querySelector(selector); }
function $all(selector, root) { return Array.prototype.slice.call((root || document).querySelectorAll(selector)); }

// Builds an element: el("p", {className: "note"}, "text", childElement)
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

function money(amount) {
  return "Rs. " + Number(amount).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function plural(n, word) { return n + " " + word + (n === 1 ? "" : "s"); }

function titleCase(word) { return word.charAt(0) + word.slice(1).toLowerCase(); }

var TYPE_NAMES = { CAR: "Cars", BIKE: "Bikes", TRUCK: "Trucks" };

// ---------------- Talking to the Java server ----------------

function api(path, fields) {
  var options = { method: "GET" };
  if (fields) {
    options.method = "POST";
    options.headers = { "Content-Type": "application/x-www-form-urlencoded" };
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

function say(target, message, isError) {
  target.textContent = message;
  target.className = "form-msg " + (isError ? "is-error" : "is-ok");
}

function refresh() {
  return Promise.all([api("/api/vehicles"), api("/api/customers"), api("/api/rentals"), api("/api/summary")])
    .then(function (results) {
      state.vehicles = results[0];
      state.customers = results[1];
      state.rentals = results[2];
      state.summary = results[3];
      renderAll();
    })
    .catch(function () { /* the offline banner already says what to do */ });
}

function vehicleById(id) {
  for (var i = 0; i < state.vehicles.length; i++) { if (state.vehicles[i].id === id) { return state.vehicles[i]; } }
  return null;
}

function activeRentalFor(vehicleId) {
  for (var i = 0; i < state.rentals.length; i++) {
    var r = state.rentals[i];
    if (!r.returned && r.vehicleId === vehicleId) { return r; }
  }
  return null;
}

// ---------------- Number plates ----------------

// White plate for private cars and bikes, yellow for commercial trucks, green for EVs.
function plate(vehicleId, large) {
  var v = vehicleById(vehicleId);
  var kind = "private";
  if (v && v.type === "TRUCK") { kind = "commercial"; }
  else if (v && v.type === "CAR" && /, EV$/.test(v.details)) { kind = "ev"; }
  return el("span", { className: "plate plate--" + kind + (large ? " plate--lg" : "") },
    el("span", { className: "plate-ind", "aria-hidden": "true", text: "IND" }),
    el("span", { className: "plate-num", text: vehicleId }));
}

// ---------------- Views and navigation ----------------

var VIEWS = ["yard", "rent", "return", "fleet", "customers", "rentals", "price"];

function showView(name, moveFocus) {
  if (VIEWS.indexOf(name) < 0) { name = "yard"; }
  $all(".view").forEach(function (view) { view.hidden = view.getAttribute("data-view") !== name; });
  $all("[data-nav]").forEach(function (link) {
    if (link.getAttribute("data-nav") === name) { link.setAttribute("aria-current", "page"); }
    else { link.removeAttribute("aria-current"); }
  });
  if (moveFocus) {
    var heading = $(".view[data-view='" + name + "'] h1");
    heading.setAttribute("tabindex", "-1");
    heading.focus();
  }
  if (name === "rent") { quoteRent(); }
  if (name === "return") { quoteReturn(); }
  if (name === "price") { quotePrice(); }
}

function goTo(name) {
  if (location.hash === "#" + name) { showView(name, true); refresh(); }
  else { location.hash = name; }
}

window.addEventListener("hashchange", function () {
  showView(location.hash.slice(1), true);
  refresh();
});

function renderAll() {
  renderYard();
  fillCustomerSelects();
  renderRentForm();
  renderReturnForm();
  renderFleet();
  renderCustomers();
  renderRentals();
  renderPriceForm();
}

// ---------------- Yard ----------------

function renderYard() {
  var s = state.summary;
  var out = s.activeRentals;
  $("#yard-line").textContent = s.available + " of " + plural(s.vehicles, "vehicle") + " ready to rent, "
    + out + " out on rent, " + s.inMaintenance + " in maintenance.";

  var yard = $("#yard-bays");
  yard.replaceChildren();
  state.vehicles.forEach(function (v) {
    var bay;
    if (v.status === "Rented") {
      var r = activeRentalFor(v.id);
      bay = el("article", { className: "bay bay--out" },
        plate(v.id, true),
        el("p", { className: "bay-name", text: v.name }),
        el("p", { className: "bay-detail", text: v.details }),
        el("p", { className: "bay-status" },
          el("strong", { text: "Out on rent" }),
          r ? r.customerName + ", booked for " + plural(r.daysBooked, "day") : ""),
        el("button", { className: "btn btn--small btn--on-asphalt", type: "button", text: "Return",
          onclick: function () { pendingVehicle.ret = v.id; goTo("return"); } }));
    } else if (v.status === "Maintenance") {
      bay = el("article", { className: "bay bay--fix" },
        plate(v.id, true),
        el("p", { className: "bay-name", text: v.name }),
        el("p", { className: "bay-detail", text: v.details }),
        el("p", { className: "bay-status" }, el("strong", { text: "In maintenance" }), "Not available to rent"),
        el("button", { className: "btn btn--small btn--on-asphalt", type: "button", text: "Back in service",
          onclick: function () { setMaintenance(v.id, false, null); } }));
    } else {
      bay = el("article", { className: "bay bay--ready" },
        plate(v.id, true),
        el("p", { className: "bay-name", text: v.name }),
        el("p", { className: "bay-detail", text: v.details }),
        el("p", { className: "bay-status" }, el("strong", { text: "Ready" }), money(v.baseRate) + " base rate a day"),
        el("button", { className: "btn btn--small btn--on-asphalt", type: "button", text: "Rent",
          onclick: function () { pendingVehicle.rent = v.id; goTo("rent"); } }));
    }
    bay.setAttribute("aria-label", v.id + " " + v.name);
    yard.appendChild(bay);
  });

  var figures = $("#figures");
  figures.replaceChildren();
  var most = s.mostRented ? s.mostRented.id + ", " + plural(s.mostRented.timesRented, "rental") : "None yet";
  [["Revenue (incl. GST)", money(s.revenue)],
   ["Rentals", String(s.rentals)],
   ["Out on rent now", String(s.activeRentals)],
   ["Customers", String(s.customers)],
   ["Most rented", most]].forEach(function (pair) {
    figures.appendChild(el("div", null, el("dt", { text: pair[0] }), el("dd", { text: pair[1] })));
  });

  var bars = $("#type-bars");
  bars.replaceChildren();
  var max = 0;
  s.byType.forEach(function (t) { if (t.revenue > max) { max = t.revenue; } });
  s.byType.forEach(function (t) {
    var share = max > 0 ? (t.revenue / max) * 100 : 0;
    bars.appendChild(el("div", null,
      el("div", { className: "bar-label" }, el("span", { text: TYPE_NAMES[t.type] }), el("span", { text: money(t.revenue) })),
      el("div", { className: "bar-track", "aria-hidden": "true" }, el("div", { className: "bar-fill", style: "width:" + share + "%" })),
      el("div", { className: "bar-sub", text: plural(t.vehicles, "vehicle") + ", " + plural(t.rentals, "rental") })));
  });

  var tiers = $("#tier-list");
  tiers.replaceChildren();
  s.byTier.forEach(function (t) {
    tiers.appendChild(el("li", null,
      el("span", { text: titleCase(t.tier) + " (" + t.discountPercent + "% off)" }),
      el("span", { text: plural(t.customers, "customer") })));
  });
}

// ---------------- Shared form pieces ----------------

function fillSelect(select, options, emptyText) {
  var previous = select.value;
  select.replaceChildren();
  if (options.length === 0) {
    var none = new Option(emptyText, "");
    none.disabled = true;
    select.appendChild(none);
    return;
  }
  options.forEach(function (o) { select.appendChild(new Option(o[1], o[0])); });
  if (previous && options.some(function (o) { return o[0] === previous; })) { select.value = previous; }
}

function fillCustomerSelects() {
  var options = state.customers.map(function (c) {
    return [c.id, c.name + " (" + c.id + ", " + titleCase(c.tier) + ")"];
  });
  $all("select[data-customers]").forEach(function (select) { fillSelect(select, options, "No customers yet"); });
}

// Shows only the fields that apply to the chosen vehicle type (insurance for cars, and so on).
function showFieldsFor(form, type) {
  $all("[data-for]", form).forEach(function (node) {
    var show = node.getAttribute("data-for") === type;
    node.hidden = !show;
    var input = $("input", node);
    if (!show && input && input.type === "checkbox") { input.checked = false; }
  });
}

function vehicleOption(v) { return [v.id, v.id + ", " + v.name]; }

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

// ---------------- The bill ----------------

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
  var tierNote = r.discountPercent > 0 ? titleCase(r.tier) + " member, " + r.discountPercent + "% off" : "Regular customers get no discount";
  lines.appendChild(billLine("Tier discount", tierNote, (r.discount > 0 ? "− " : "") + money(r.discount)));
  lines.appendChild(billLine("GST", state.config ? Number(state.config.gstPercent) + "% on " + money(r.afterDiscount) : null, money(r.gst)));
  target.replaceChildren(lines,
    el("div", { className: "bill-total" }, el("span", { text: "Total" }), el("span", { text: money(r.total) })));
}

// ---------------- Rent ----------------

var quoteRent = quoter($("#rent-bill"), function () {
  var form = $("#rent-form");
  var f = formFields(form);
  if (!f.customerId || !f.vehicleId) {
    billMessage($("#rent-bill"), "Choose a customer and a vehicle to see the price.");
    return null;
  }
  return { customerId: f.customerId, vehicleId: f.vehicleId, daysBooked: f.days, km: f.km || "0",
           insurance: f.insurance || "", helmet: f.helmet || "" };
});

function renderRentForm() {
  var select = $("#rent-vehicle");
  var ready = state.vehicles.filter(function (v) { return v.readyToRent; });
  fillSelect(select, ready.map(vehicleOption), "No vehicle is free right now");
  if (pendingVehicle.rent && vehicleById(pendingVehicle.rent)) { select.value = pendingVehicle.rent; }
  pendingVehicle.rent = null;
  updateRentFields();
}

function updateRentFields() {
  var v = vehicleById($("#rent-vehicle").value);
  showFieldsFor($("#rent-form"), v ? v.type : "");
  if (state.config) {
    $("#truck-note").textContent = "Truck insurance is required at " + money(state.config.truckInsurance)
      + " a day, and " + money(state.config.truckPerKm) + " per km is charged on return.";
  }
  quoteRent();
}

$("#rent-vehicle").addEventListener("change", updateRentFields);
$("#rent-form").addEventListener("input", quoteRent);

$("#rent-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  var f = formFields(form);
  var button = $("button[type=submit]", form);
  button.disabled = true;
  api("/api/rent", { customerId: f.customerId || "", vehicleId: f.vehicleId || "", days: f.days,
                     insurance: f.insurance || "", helmet: f.helmet || "" })
    .then(function (r) {
      say(msg, "Rented " + r.vehicleId + " " + r.vehicleName + " to " + r.customerName
        + " for " + plural(r.daysBooked, "day") + ".", false);
      return refresh();
    }, function (error) { say(msg, error.message, true); })
    .then(function () { button.disabled = false; });
});

// ---------------- Return ----------------

var quoteReturn = quoter($("#return-bill"), function () {
  var form = $("#return-form");
  var r = activeRentalFor($("#return-vehicle").value);
  if (!r) { billMessage($("#return-bill"), "Choose a vehicle to see its bill."); return null; }
  var f = formFields(form);
  return { customerId: r.customerId, vehicleId: r.vehicleId, daysBooked: r.daysBooked, daysUsed: f.daysUsed,
           km: f.km || "0", insurance: r.insurance ? "true" : "", helmet: r.helmet ? "true" : "" };
});

function renderReturnForm() {
  var active = state.rentals.filter(function (r) { return !r.returned; });
  $("#return-empty").hidden = active.length > 0;
  $("#return-split").hidden = active.length === 0;
  var select = $("#return-vehicle");
  var before = select.value;
  fillSelect(select, active.map(function (r) {
    return [r.vehicleId, r.vehicleId + ", " + r.vehicleName + " (" + r.customerName + ")"];
  }), "Nothing is out on rent");
  if (pendingVehicle.ret && activeRentalFor(pendingVehicle.ret)) { select.value = pendingVehicle.ret; }
  pendingVehicle.ret = null;
  if (select.value !== before) { updateReturnFields(true); } else { updateReturnFields(false); }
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
    var days = form.elements.daysUsed;
    if (resetDays || !days.value) { days.value = r.daysBooked; }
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
      showInvoice(result);
      return refresh();
    }, function (error) { say(msg, error.message, true); })
    .then(function () { button.disabled = false; });
});

// ---------------- Fleet ----------------

function setMaintenance(vehicleId, on, msg) {
  api("/api/maintenance", { vehicleId: vehicleId, on: on ? "true" : "false" })
    .then(function (v) {
      if (msg) { say(msg, v.id + " is " + (on ? "in maintenance." : "back in service."), false); }
      return refresh();
    }, function (error) { if (msg) { say(msg, error.message, true); } });
}

function renderFleet() {
  var checked = $("input[name=fleet-type]:checked");
  var type = checked ? checked.value : "ALL";
  var body = $("#fleet-body");
  body.replaceChildren();
  state.vehicles.filter(function (v) { return type === "ALL" || v.type === type; }).forEach(function (v) {
    var action = null;
    if (v.status === "Available") {
      action = el("button", { className: "btn btn--small btn--quiet", type: "button", text: "Send to maintenance",
        onclick: function () { setMaintenance(v.id, true, $("#fleet-msg")); } });
    } else if (v.status === "Maintenance") {
      action = el("button", { className: "btn btn--small", type: "button", text: "Back in service",
        onclick: function () { setMaintenance(v.id, false, $("#fleet-msg")); } });
    }
    body.appendChild(el("tr", null,
      el("td", null, plate(v.id)),
      el("td", { text: v.name }),
      el("td", { text: v.details }),
      el("td", { className: "num", text: money(v.baseRate) }),
      el("td", { className: "num", text: String(v.timesRented) }),
      el("td", null, el("span", { className: "status status--" + v.status, text: v.status === "Rented" ? "Out on rent" : v.status })),
      el("td", null, action)));
  });
}

$("#fleet-filter").addEventListener("change", renderFleet);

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
    say(msg, "Added " + v.id + " " + v.name + ". It is ready to rent.", false);
    form.elements.brand.value = "";
    form.elements.model.value = "";
    return refresh();
  }, function (error) { say(msg, error.message, true); });
});

// ---------------- Customers ----------------

var selectedCustomer = null;

function renderCustomers() {
  if (state.config) {
    $("#tier-rule").textContent = "Customers move to Silver after " + state.config.silverAt + " completed rentals and to Gold after "
      + state.config.goldAt + ". The discount is taken off the subtotal before GST.";
  }
  var body = $("#customer-body");
  body.replaceChildren();
  state.customers.forEach(function (c) {
    var row = el("tr", { className: c.id === selectedCustomer ? "is-selected" : "" },
      el("td", { text: c.id }),
      el("td", { text: c.name }),
      el("td", { text: c.phone }),
      el("td", { text: titleCase(c.tier) + (c.discountPercent ? " (" + c.discountPercent + "% off)" : "") }),
      el("td", { className: "num", text: String(c.completedRentals) }),
      el("td", null, el("button", { className: "btn btn--small btn--quiet", type: "button", text: "View",
        "aria-label": "View " + c.name, onclick: function () { selectedCustomer = c.id; renderCustomers(); $("#profile").focus(); } })));
    body.appendChild(row);
  });
  renderProfile();
}

function renderProfile() {
  var box = $("#profile");
  var c = null;
  state.customers.forEach(function (x) { if (x.id === selectedCustomer) { c = x; } });
  if (!c) { box.hidden = true; return; }
  box.hidden = false;
  box.setAttribute("tabindex", "-1");
  box.replaceChildren();
  box.appendChild(el("h2", { text: c.name }));
  box.appendChild(el("p", { className: "profile-meta", text: c.id + ", phone " + c.phone + ", " + titleCase(c.tier) + " tier" }));

  var progress;
  if (c.tier === "GOLD") {
    progress = el("div", { className: "progress" }, "Top tier: " + c.discountPercent + "% off every rental.");
  } else {
    var nextName = c.tier === "SILVER" ? "Gold" : "Silver";
    var target = c.tier === "SILVER" ? state.config.goldAt : state.config.silverAt;
    var pct = Math.min(100, (c.completedRentals / target) * 100);
    progress = el("div", { className: "progress" },
      plural(c.rentalsToNextTier, "more completed rental") + " to reach " + nextName + ".",
      el("div", { className: "progress-track", "aria-hidden": "true" },
        el("div", { className: "progress-fill", style: "width:" + pct + "%" })));
  }
  box.appendChild(progress);

  var mine = state.rentals.filter(function (r) { return r.customerId === c.id; });
  if (mine.length === 0) {
    box.appendChild(el("p", { className: "note", text: "No rentals in this session yet." }));
    return;
  }
  var list = el("ul", { className: "history" });
  mine.forEach(function (r) {
    list.appendChild(el("li", null, plate(r.vehicleId), r.vehicleName,
      r.returned ? el("span", { className: "amount", text: money(r.total) }) : el("span", { className: "amount", text: "Out on rent" }),
      r.returned ? invoiceButton(r.invoice) : null));
  });
  box.appendChild(list);
}

$("#customer-form").addEventListener("submit", function (event) {
  event.preventDefault();
  var form = event.target;
  var msg = $(".form-msg", form);
  api("/api/customers", formFields(form)).then(function (c) {
    say(msg, "Registered " + c.name + " as " + c.id + ".", false);
    form.reset();
    selectedCustomer = c.id;
    return refresh();
  }, function (error) { say(msg, error.message, true); });
});

// ---------------- Rentals ----------------

function invoiceButton(invoiceId) {
  return el("button", { className: "btn btn--small btn--quiet", type: "button", text: "View invoice",
    "aria-label": "View invoice " + invoiceId, onclick: function () { openInvoice(invoiceId); } });
}

function renderRentals() {
  var checked = $("input[name=rental-state]:checked");
  var show = checked ? checked.value : "ALL";
  var list = state.rentals.filter(function (r) {
    return show === "ALL" || (show === "ACTIVE" && !r.returned) || (show === "RETURNED" && r.returned);
  });
  $("#rental-empty").hidden = state.rentals.length > 0;
  var body = $("#rental-body");
  body.replaceChildren();
  list.slice().reverse().forEach(function (r) {
    var days = r.returned ? r.daysUsed + " used of " + r.daysBooked : r.daysBooked + " booked";
    body.appendChild(el("tr", null,
      el("td", { text: r.returned ? r.invoice : "Out on rent" }),
      el("td", { text: r.customerName }),
      el("td", null, plate(r.vehicleId)),
      el("td", { text: r.vehicleName }),
      el("td", { className: "num", text: days }),
      el("td", { className: "num", text: r.returned ? money(r.total) : "Not billed yet" }),
      el("td", null, r.returned ? invoiceButton(r.invoice) : null)));
  });
}

$("#rental-filter").addEventListener("change", renderRentals);

// ---------------- Invoice dialog ----------------

function showInvoice(result) {
  var dialog = $("#invoice-dialog");
  $("#invoice-title").textContent = "Invoice " + result.rental.invoice;
  $("#invoice-text").textContent = result.text;
  $("#invoice-saved").textContent = "Saved as invoices/" + result.rental.invoice + ".txt in the project folder.";
  var upgrade = $("#upgrade");
  if (result.upgradedTo) {
    var tier = null;
    state.summary.byTier.forEach(function (t) { if (t.tier === result.upgradedTo) { tier = t; } });
    upgrade.textContent = result.rental.customerName + " is now a " + titleCase(result.upgradedTo) + " member"
      + (tier ? " and gets " + tier.discountPercent + "% off future rentals." : ".");
    upgrade.hidden = false;
  } else {
    upgrade.hidden = true;
  }
  if (!dialog.open) { dialog.showModal(); }
}

function openInvoice(invoiceId) {
  api("/api/invoice?id=" + encodeURIComponent(invoiceId)).then(function (result) {
    result.upgradedTo = null;
    showInvoice(result);
  }, function (error) { alert(error.message); });
}

$("#invoice-close").addEventListener("click", function () { $("#invoice-dialog").close(); });
$("#invoice-print").addEventListener("click", function () { window.print(); });

// ---------------- Price check ----------------

var quotePrice = quoter($("#price-bill"), function () {
  var f = formFields($("#price-form"));
  if (!f.customerId || !f.vehicleId) {
    billMessage($("#price-bill"), "Choose a customer and a vehicle to see the price.");
    return null;
  }
  return { customerId: f.customerId, vehicleId: f.vehicleId, daysBooked: f.daysBooked, daysUsed: f.daysUsed,
           km: f.km || "0", insurance: f.insurance || "", helmet: f.helmet || "" };
});

function renderPriceForm() {
  fillSelect($("#price-vehicle"), state.vehicles.map(vehicleOption), "No vehicles yet");
  var v = vehicleById($("#price-vehicle").value);
  showFieldsFor($("#price-form"), v ? v.type : "");
}

$("#price-vehicle").addEventListener("change", function () {
  var v = vehicleById($("#price-vehicle").value);
  showFieldsFor($("#price-form"), v ? v.type : "");
  quotePrice();
});
$("#price-form").addEventListener("input", quotePrice);

function renderRules() {
  var c = state.config;
  var rules = [
    "Car: " + money(c.carRate) + " a day. 7-seaters add " + money(c.sevenSeaterExtra) + " a day. Electric cars get "
      + Number(c.evDiscountPercent) + "% off the rent. Insurance is optional at " + money(c.carInsurance) + " a day.",
    "Bike: " + money(c.bikeRate) + " a day, with " + Number(c.bikeLongDiscountPercent) + "% off the rent for "
      + c.bikeLongDays + " days or more. A helmet is optional at " + money(c.helmet) + " a day.",
    "Truck: " + money(c.truckRate) + " a day plus " + money(c.truckPerKm) + " per km. Trucks over "
      + Number(c.heavyLimit) + " tonnes add " + money(c.heavyExtra) + " a day. Insurance is required at "
      + money(c.truckInsurance) + " a day.",
    "Late return: each extra day costs " + Number(c.latePenaltyPercent) + "% of the base daily rate, on top of the rent.",
    "The tier discount comes off the subtotal, then " + Number(c.gstPercent) + "% GST is added."
  ];
  var list = $("#rules-list");
  list.replaceChildren();
  rules.forEach(function (text) { list.appendChild(el("li", { text: text })); });
  $all("[data-price]").forEach(function (node) {
    node.textContent = "(" + money(c[node.getAttribute("data-price")]) + " a day)";
  });
}

// ---------------- Start ----------------

api("/api/config").then(function (config) {
  state.config = config;
  renderRules();
  return refresh();
}).then(function () {
  showView(location.hash.slice(1), false);
}).catch(function () { /* offline banner is showing */ });
