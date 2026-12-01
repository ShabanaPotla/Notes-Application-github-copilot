const form = document.getElementById("note-form");
const noteId = document.getElementById("note-id");
const title = document.getElementById("title");
const description = document.getElementById("description");
const notesElement = document.getElementById("notes");
const errorElement = document.getElementById("error");
const successElement = document.getElementById("success");
const cancel = document.getElementById("cancel");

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
    if (!notes.length) {
      notesElement.innerHTML = '<div class="col-12"><p class="alert alert-secondary">No notes available.</p></div>';
      return;
    }
    notesElement.innerHTML = notes.map(note => `
      <div class="col-md-6">
        <article class="card h-100"><div class="card-body">
          <h2 class="h5">${escapeText(note.title)}</h2>
          <p class="note-description">${escapeText(note.description)}</p>
          <button class="btn btn-sm btn-outline-primary" onclick="editNote(${note.id})">Edit</button>
          <button class="btn btn-sm btn-outline-danger" onclick="deleteNote(${note.id})">Delete</button>
        </div></article>
      </div>`).join("");
  } catch (error) { showError(error); }
}

function showError(error) {
  successElement.classList.add("d-none");
  errorElement.textContent = error.message;
  errorElement.classList.remove("d-none");
}

function showSuccess(message) {
  errorElement.classList.add("d-none");
  successElement.textContent = message;
  successElement.classList.remove("d-none");
}

form.addEventListener("submit", async event => {
  event.preventDefault();
  const payload = { title: title.value.trim(), description: description.value.trim() };
  try {
    if (noteId.value) {
      await api(`/api/notes/${noteId.value}`, { method: "PUT", body: JSON.stringify(payload) });
      showSuccess("Note updated successfully.");
    } else {
      await api("/api/notes", { method: "POST", body: JSON.stringify(payload) });
      showSuccess("Note created successfully.");
    }
    resetForm();
    await loadNotes();
  } catch (error) { showError(error); }
});

async function editNote(id) {
  try {
    const note = await api(`/api/notes/${id}`);
    noteId.value = note.id;
    title.value = note.title;
    description.value = note.description;
    cancel.classList.remove("d-none");
  } catch (error) { showError(error); }
}

async function deleteNote(id) {
  if (!confirm("Delete this note?")) return;
  try {
    await api(`/api/notes/${id}`, { method: "DELETE" });
    showSuccess("Note deleted successfully.");
    await loadNotes();
  } catch (error) { showError(error); }
}

function resetForm() {
  form.reset();
  noteId.value = "";
  cancel.classList.add("d-none");
}

cancel.addEventListener("click", resetForm);
loadNotes();
