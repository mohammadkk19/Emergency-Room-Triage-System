const LEVELS = ["", "Critical", "Emergency", "Urgent", "Less Urgent", "Non Urgent"];
const $ = id => document.getElementById(id);
let patients = [], found = -1, busy = false;

LEVELS.slice(1).forEach((name, i) => $("severity").add(new Option(`${i + 1} - ${name}`, i + 1)));
$("severity").add(new Option("Select severity", ""), 0);
$("severity").value = "";


const COMPLAINTS = {
  1: ["Cardiac arrest", "Not breathing or choking", "Unresponsive / unconscious", "Severe allergic reaction (anaphylaxis)", "Uncontrolled heavy bleeding", "Ongoing seizure", "Major trauma (serious road accident)"],
  2: ["Chest pain", "Severe difficulty breathing", "Stroke symptoms", "Head injury with blackout", "Snake bite", "Poisoning or overdose", "Severe burns", "Open fracture", "Suicidal thoughts or self-harm", "Seizure stopped, now drowsy", "Fever in a baby under 3 months"],
  3: ["Moderate abdominal pain", "Asthma, mild to moderate", "Closed fracture", "High fever", "Persistent vomiting or diarrhoea", "Dog or animal bite"],
  4: ["Minor cut needing stitches", "Sprain or strain", "Earache", "Painful urination", "Mild fever"],
  5: ["Common cold", "Sore throat", "Mild skin rash", "Prescription refill", "Dressing change"]
};
const OTHER = "Other (assess manually)";
const suggested = complaint => Number(Object.keys(COMPLAINTS).find(k => COMPLAINTS[k].includes(complaint))) || "";

$("complaint").add(new Option("Select complaint", ""));
for (const [level, list] of Object.entries(COMPLAINTS)) {
  const group = document.createElement("optgroup");
  group.label = `${level} - ${LEVELS[level]}`;
  list.forEach(text => group.append(new Option(text)));
  $("complaint").append(group);
}
$("complaint").add(new Option(OTHER));


let saved = {};
try { saved = JSON.parse(localStorage.getItem("complaints")) || {}; } catch (e) {}
const keyOf = p => JSON.stringify([p.id, p.name, p.arrival]);
const complaintOf = p => saved[keyOf(p)] || "Not recorded";
function remember(id, complaint) {
  const p = patients.find(x => x.id === id.trim().toUpperCase());
  if (!p || !complaint) return;
  saved[keyOf(p)] = complaint;
  try { localStorage.setItem("complaints", JSON.stringify(saved)); } catch (e) {}
}

function showHint() {
  const complaint = $("complaint").value, level = suggested(complaint), chosen = Number($("severity").value);
  $("hint").textContent = complaint === OTHER ? "Assess the patient and choose the severity yourself."
    : !level ? ""
    : chosen === level ? `Suggested by complaint: ${level} - ${LEVELS[level]}. Change it if the patient looks worse or better.`
    : `Manually set. The complaint suggests ${level} - ${LEVELS[level]}.`;
}
function clearForm() {
  $("id").value = $("name").value = $("complaint").value = $("severity").value = "";
  showHint();
}
$("complaint").onchange = () => { $("severity").value = suggested($("complaint").value); showHint(); };
$("severity").onchange = showHint;

function el(tag, text, cls) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (cls) node.className = cls;
  return node;
}

function notify(text, ok) {
  $("message").textContent = text;
  $("message").className = ok ? "" : "error";
}

async function send(action, values) {
  const form = values || { id: $("id").value, name: $("name").value, severity: $("severity").value, complaint: $("complaint").value };
  if (action === "admit" && !form.complaint) { notify("Select a complaint before admitting.", false); return false; }
  const options = action === "list" ? {} : { method: "POST", body: new URLSearchParams(form) };
  try {
    const data = await (await fetch("/api/" + action, options)).json();
    $("status").textContent = "Server connected";
    $("status").className = "";
    patients = data.patients;
    if (data.ok && (action === "admit" || action === "update")) remember(form.id, form.complaint);
    if (action !== "list") {
      found = data.found;
      notify(data.message, data.ok);
      const item = el("li", data.message, data.ok ? "" : "error");
      item.prepend(el("time", new Date().toLocaleTimeString()));
      $("log").prepend(item);
      if (data.ok && action === "admit") { clearForm(); $("id").focus(); }
    }
    render();
    return data.ok;
  } catch (error) {
    $("status").textContent = "Server offline";
    $("status").className = "off";
    notify("Cannot reach the server. Is run.bat still open?", false);
    return false;
  }
}

const byPriority = (a, b) => a.severity - b.severity || a.arrival - b.arrival;

function select(p) {
  $("id").value = p.id;
  $("name").value = p.name;
  $("complaint").value = saved[keyOf(p)] || "";
  $("severity").value = p.severity;
  showHint();
  notify(`Selected ${p.name} (${p.id}).`, true);
}

function render() {
  $("stats").replaceChildren(...LEVELS.slice(1).map((name, i) => {
    const box = el("div", "", "stat s" + (i + 1));
    box.append(el("strong", patients.filter(p => p.severity === i + 1).length), el("span", name));
    return box;
  }));

  const first = patients[0];
  $("next").textContent = first ? `${first.name} (${first.id})` : "No one is waiting";
  $("nextInfo").textContent = first ? `${complaintOf(first)}. Severity ${first.severity}, ${LEVELS[first.severity]}. Arrival number ${first.arrival}.` : "";
  $("nextCard").className = "card next" + (first ? " s" + first.severity : "");
  $("count").textContent = patients.length;

  const text = $("filter").value.trim().toLowerCase();
  let list = patients.map((p, index) => ({ ...p, index }));
  if ($("order").value === "serve") list.sort(byPriority);
  list = list.filter(p => [p.id, p.name, complaintOf(p)].join(" ").toLowerCase().includes(text));
  $("empty").hidden = list.length > 0;
  $("rows").replaceChildren(...list.map(p => {
    const row = el("tr", "", p.index === found ? "found" : "");
    row.tabIndex = 0;
    row.onclick = () => select(p);
    row.onkeydown = e => { if (e.key === "Enter") select(p); };
    row.append(el("td", p.index), el("td", p.id), el("td", p.name), el("td", complaintOf(p)));
    const cell = el("td", "");
    cell.append(el("span", `${p.severity} - ${LEVELS[p.severity]}`, "tag s" + p.severity));
    row.append(cell, el("td", p.arrival));
    return row;
  }));
}

async function run(action) {
  if (busy) return;
  busy = true;
  await send(action);
  busy = false;
}

document.querySelectorAll("[data-action]").forEach(b => b.onclick = () => {
  if (b.dataset.action === "remove" && !b.dataset.sure) {
    b.dataset.sure = 1;
    b.textContent = "Click to confirm";
    setTimeout(() => { delete b.dataset.sure; b.textContent = "Remove"; }, 3000);
    return;
  }
  if (b.dataset.action === "remove") { delete b.dataset.sure; b.textContent = "Remove"; }
  run(b.dataset.action);
});

$("sample").onclick = async () => {
  if (busy) return;
  busy = true;
  const names = ["Ali:High fever", "Bilal:Cardiac arrest", "Sara:Sprain or strain", "Hina:Common cold", "Usman:Chest pain", "Ayesha:Closed fracture", "Hamza:Earache"];
  let n = 101;
  for (const entry of names) {
    const [name, complaint] = entry.split(":"), severity = suggested(complaint);
    while (patients.some(p => p.id === "P" + n)) n++;
    if (!await send("admit", { id: "P" + n++, name, severity, complaint })) break;
  }
  busy = false;
};

$("export").onclick = () => {

  const safe = v => `"${String(v).replace(/^[=+\-@]/, "'$&").replace(/"/g, '""')}"`;
  const rows = [["ID", "Name", "Complaint", "Severity", "Arrival"], ...[...patients].sort(byPriority).map(p => [p.id, p.name, complaintOf(p), p.severity, p.arrival])];
  const link = document.createElement("a");
  link.href = URL.createObjectURL(new Blob([rows.map(r => r.map(safe).join(",")).join("\r\n")], { type: "text/csv" }));
  link.download = "triage_queue.csv";
  link.click();
  URL.revokeObjectURL(link.href);
};

$("filter").oninput = render;
$("order").onchange = render;
$("id").onkeydown = $("name").onkeydown = e => { if (e.key === "Enter") run("admit"); };
document.addEventListener("keydown", e => { if (e.altKey && e.code === "KeyS") { e.preventDefault(); run("serve"); } });
$("theme").onclick = () => {
  const dark = document.body.classList.toggle("dark");
  $("theme").textContent = dark ? "Light mode" : "Dark mode";
};
send("list");
