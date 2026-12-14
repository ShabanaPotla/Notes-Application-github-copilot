const form = document.getElementById("note-form");
const noteId = document.getElementById("note-id");
const title = document.getElementById("title");
const description = document.getElementById("description");
const notesElement = document.getElementById("notes");
const errorElement = document.getElementById("error");
const successElement = document.getElementById("success");
const cancel = document.getElementById("cancel");
const countElement = document.getElementById("count");
const formTitle = document.getElementById("form-title");
const formIcon = document.getElementById("form-icon");
const confirmButton = document.getElementById("confirm-delete");
const confirmModal = new bootstrap.Modal(document.getElementById("confirm-modal"));

const STRIPES = ["#6366f1", "#8b5cf6", "#ec4899", "#f59e0b", "#10b981", "#0ea5e9"];
let pendingDeleteId = null;
let hideTimer = null;

async function api(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: options.body ? { "Content-Type": "application/json" } : undefined
  });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try { message = (await response.json()).error || message; } catch (_) {}
    throw new Error(message);
  }
  return response.status === 204 ? null : response.json();
}

function escapeText(value) {
  const element = document.createElement("div");
  element.textContent = value;
  return element.innerHTML;
}

async function loadNotes() {
  try {
    errorElement.classList.add("d-none");
    const notes = await api("/api/notes");
    countElement.textContent = `${notes.length} ${notes.length === 1 ? "note" : "notes"}`;
    if (!notes.length) {
      notesElement.innerHTML = `
        <div class="col-12"><div class="empty">
          <i class="bi bi-journal-plus"></i>
          <p>No notes available.</p>
        </div></div>`;
      return;
    }
    notesElement.innerHTML = notes.map((note, index) => `
      <div class="col-md-6">
        <article class="note-card" style="--stripe:${STRIPES[note.id % STRIPES.length]}; animation-delay:${Math.min(index, 8) * 40}ms">
          <div class="card-body">
            <h2 class="note-title">${escapeText(note.title)}</h2>
            <p class="note-description">${escapeText(note.description)}</p>
            <div class="note-actions">
              <button class="icon-btn edit" data-action="edit" data-id="${note.id}"><i class="bi bi-pencil"></i> Edit</button>
              <button class="icon-btn delete" data-action="delete" data-id="${note.id}"><i class="bi bi-trash3"></i> Delete</button>
            </div>
          </div>
        </article>
      </div>`).join("");
  } catch (error) { showError(error); }
}

function flash(element) {
  clearTimeout(hideTimer);
  element.classList.remove("d-none");
  hideTimer = setTimeout(() => element.classList.add("d-none"), 5000);
}

function showError(error) {
  successElement.classList.add("d-none");
  errorElement.textContent = error.message;
  flash(errorElement);
}

function showSuccess(message) {
  errorElement.classList.add("d-none");
  successElement.textContent = message;
  flash(successElement);
}

notesElement.addEventListener("click", event => {
  const button = event.target.closest("button[data-action]");
  if (!button) return;
  const id = Number(button.dataset.id);
  if (button.dataset.action === "edit") editNote(id);
  else deleteNote(id);
});

const saveButton = document.getElementById("save");
const newKey = () => (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`);
// One key per create attempt: a retry of the same submission reuses it, so the server stores one note.
let createKey = newKey();

// Editing the text makes it a different submission, so it must not reuse an earlier key.
[title, description].forEach(field => field.addEventListener("input", () => { createKey = newKey(); }));

form.addEventListener("submit", async event => {
  event.preventDefault();
  if (saveButton.disabled) return;
  const payload = { title: title.value.trim(), description: description.value.trim() };
  saveButton.disabled = true;
  try {
    if (noteId.value) {
      await api(`/api/notes/${noteId.value}`, { method: "PUT", body: JSON.stringify(payload) });
      showSuccess("Note updated successfully.");
    } else {
      await api("/api/notes", { method: "POST", body: JSON.stringify({ ...payload, requestKey: createKey }) });
      showSuccess("Note created successfully.");
    }
    resetForm();
    await loadNotes();
  } catch (error) { showError(error); }
  finally { saveButton.disabled = false; }
});

async function editNote(id) {
  try {
    const note = await api(`/api/notes/${id}`);
    noteId.value = note.id;
    title.value = note.title;
    description.value = note.description;
    cancel.classList.remove("d-none");
    formTitle.textContent = "Edit note";
    formIcon.className = "bi bi-pencil-square";
    form.scrollIntoView({ behavior: "smooth", block: "center" });
    title.focus();
  } catch (error) { showError(error); }
}

function deleteNote(id) {
  pendingDeleteId = id;
  confirmModal.show();
}

confirmButton.addEventListener("click", async () => {
  const id = pendingDeleteId;
  pendingDeleteId = null;
  confirmModal.hide();
  if (id === null) return;
  try {
    await api(`/api/notes/${id}`, { method: "DELETE" });
    showSuccess("Note deleted successfully.");
    await loadNotes();
  } catch (error) { showError(error); }
});

function resetForm() {
  form.reset();
  noteId.value = "";
  createKey = newKey();
  cancel.classList.add("d-none");
  formTitle.textContent = "New note";
  formIcon.className = "bi bi-plus-circle-fill";
}

cancel.addEventListener("click", resetForm);
loadNotes();
