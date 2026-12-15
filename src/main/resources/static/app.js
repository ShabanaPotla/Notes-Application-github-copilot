const form = document.getElementById("note-form");
const noteId = document.getElementById("note-id");
const title = document.getElementById("title");
const description = document.getElementById("description");
const notesElement = document.getElementById("notes");
const errorElement = document.getElementById("error");
const successElement = document.getElementById("success");
const cancel = document.getElementById("cancel");
const saveButton = document.getElementById("save");
const countElement = document.getElementById("count");
const formTitle = document.getElementById("form-title");
const loadingStatus = document.getElementById("loading-status");
const confirmDialog = document.getElementById("confirm-modal");
const confirmButton = document.getElementById("confirm-delete");
const cancelDelete = document.getElementById("cancel-delete");

let busy = false;
let pendingDeleteId = null;
let hideTimer = null;
const newKey = () => (globalThis.crypto?.randomUUID ? globalThis.crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`);
// Reuse a create key after failure until the user changes or resets the draft.
let createKey = newKey();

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

function setBusy(value, message = "") {
  busy = value;
  [title, description, saveButton, cancel].forEach(element => { element.disabled = value; });
  notesElement.querySelectorAll("button").forEach(button => { button.disabled = value || button.dataset.loading === "true"; });
  form.setAttribute("aria-busy", String(value));
  loadingStatus.textContent = message;
}

function flash(element) {
  clearTimeout(hideTimer);
  element.hidden = false;
  hideTimer = setTimeout(() => { element.hidden = true; }, 5000);
}

function showError(error) {
  successElement.hidden = true;
  errorElement.textContent = error.message;
  flash(errorElement);
}

function showSuccess(message) {
  errorElement.hidden = true;
  successElement.textContent = message;
  flash(successElement);
}

function actionButton(label, action, id) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = `icon-btn ${action}`;
  button.dataset.action = action;
  button.dataset.id = String(id);
  button.textContent = label;
  button.disabled = busy;
  if (action === "details") button.setAttribute("aria-expanded", "false");
  return button;
}

async function loadNotes() {
  try {
    const notes = await api("/api/notes");
    countElement.textContent = `${notes.length} ${notes.length === 1 ? "note" : "notes"}`;
    notesElement.replaceChildren();
    if (!notes.length) {
      const empty = document.createElement("p");
      empty.className = "empty";
      empty.textContent = "No notes available.";
      notesElement.append(empty);
      return;
    }
    notes.forEach(note => {
      const card = document.createElement("article");
      card.className = "note-card";
      const heading = document.createElement("h3");
      heading.className = "note-title";
      heading.textContent = note.title;
      const preview = document.createElement("p");
      preview.className = "note-description note-preview";
      preview.textContent = note.description;
      const detail = document.createElement("div");
      detail.className = "note-detail";
      detail.hidden = true;
      detail.setAttribute("aria-live", "polite");
      const actions = document.createElement("div");
      actions.className = "note-actions";
      actions.append(actionButton("Details", "details", note.id), actionButton("Edit", "edit", note.id), actionButton("Delete", "delete", note.id));
      card.append(heading, preview, detail, actions);
      notesElement.append(card);
    });
  } catch (error) { showError(error); }
}

notesElement.addEventListener("click", event => {
  const button = event.target.closest("button[data-action]");
  if (!button || busy) return;
  const id = button.dataset.id;
  if (button.dataset.action === "details") toggleDetails(button, id);
  else if (button.dataset.action === "edit") editNote(id);
  else if (button.dataset.action === "delete") deleteNote(id);
});

async function toggleDetails(button, id) {
  const detail = button.closest(".note-card").querySelector(".note-detail");
  if (!detail.hidden) {
    detail.hidden = true;
    button.setAttribute("aria-expanded", "false");
    button.textContent = "Details";
    return;
  }
  button.dataset.loading = "true";
  button.disabled = true;
  try {
    const note = await api(`/api/notes/${encodeURIComponent(id)}`);
    detail.textContent = note.description;
    detail.hidden = false;
    button.setAttribute("aria-expanded", "true");
    button.textContent = "Hide details";
  } catch (error) { showError(error); }
  finally { delete button.dataset.loading; button.disabled = busy; }
}

[title, description].forEach(field => field.addEventListener("input", () => { createKey = newKey(); }));

form.addEventListener("submit", async event => {
  event.preventDefault();
  if (busy || confirmDialog.open) return;
  const payload = { title: title.value.trim(), description: description.value.trim() };
  let invalidField = null;
  let message = "";
  if (!payload.title) { invalidField = title; message = "Title is required"; }
  else if (!payload.description) { invalidField = description; message = "Description is required"; }
  else if (title.value.length > 200) { invalidField = title; message = "Title must be at most 200 characters"; }
  else if (description.value.length > 10000) { invalidField = description; message = "Description must be at most 10000 characters"; }
  if (invalidField) {
    showError(new Error(message));
    invalidField.focus();
    return;
  }
  setBusy(true, "Saving note…");
  try {
    if (noteId.value) {
      await api(`/api/notes/${encodeURIComponent(noteId.value)}`, { method: "PUT", body: JSON.stringify(payload) });
      showSuccess("Note updated successfully.");
    } else {
      await api("/api/notes", { method: "POST", body: JSON.stringify({ ...payload, requestKey: createKey }) });
      showSuccess("Note created successfully.");
    }
    resetForm();
    await loadNotes();
  } catch (error) { showError(error); }
  finally { setBusy(false); }
});

async function editNote(id) {
  if (busy) return;
  setBusy(true, "Loading note…");
  try {
    const note = await api(`/api/notes/${encodeURIComponent(id)}`);
    noteId.value = note.id;
    title.value = note.title;
    description.value = note.description;
    formTitle.textContent = "Edit note";
    form.scrollIntoView({ behavior: "smooth", block: "center" });
  } catch (error) { showError(error); }
  finally { setBusy(false); }
  if (noteId.value === String(id)) title.focus();
}

function deleteNote(id) {
  if (busy || confirmDialog.open) return;
  pendingDeleteId = id;
  confirmDialog.showModal();
}

cancelDelete.addEventListener("click", () => confirmDialog.close());
confirmDialog.addEventListener("close", () => { if (!confirmDialog.open) pendingDeleteId = null; });
confirmButton.addEventListener("click", async () => {
  if (busy || pendingDeleteId === null) return;
  const id = pendingDeleteId;
  pendingDeleteId = null;
  confirmDialog.close();
  setBusy(true, "Deleting note…");
  try {
    await api(`/api/notes/${encodeURIComponent(id)}`, { method: "DELETE" });
    showSuccess("Note deleted successfully.");
    await loadNotes();
  } catch (error) { showError(error); }
  finally { setBusy(false); }
});

function resetForm() {
  form.reset();
  noteId.value = "";
  createKey = newKey();
  formTitle.textContent = "New note";
}

cancel.addEventListener("click", () => { if (!busy) resetForm(); });
setBusy(true, "Loading notes…");
loadNotes().finally(() => setBusy(false));
