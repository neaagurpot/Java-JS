async function fetchJSON(url, options) { const res = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...options }); if (!res.ok) throw new Error(await res.text()); return await res.json(); }

// Tasks UI
const taskForm = document.getElementById('task-form');
const tasksList = document.getElementById('tasks');
const taskFilterButtons = document.querySelectorAll('.filters button');
let taskFilter = 'all';

async function loadTasks() {
  const qs = taskFilter === 'all' ? '' : `?status=${taskFilter}`;
  const tasks = await fetchJSON(`/api/tasks${qs}`);
  tasksList.innerHTML = '';
  for (const t of tasks) {
    const li = document.createElement('li');
    li.className = 'task';
    li.innerHTML = `
      <input type="checkbox" ${t.completed ? 'checked' : ''} />
      <div>
        <div class="title ${t.completed ? 'completed' : ''}">${t.title}</div>
        <div class="meta">${t.due_at ? new Date(t.due_at).toLocaleString() : ''} ${t.description || ''}</div>
      </div>
      <div class="actions">
        <button class="delete">Delete</button>
      </div>
    `;
    const checkbox = li.querySelector('input[type="checkbox"]');
    checkbox.addEventListener('change', async () => {
      await fetchJSON(`/api/tasks/${t.id}`, { method: 'PATCH', body: JSON.stringify({ completed: checkbox.checked }) });
      loadTasks();
    });
    li.querySelector('.delete').addEventListener('click', async () => { await fetchJSON(`/api/tasks/${t.id}`, { method: 'DELETE' }); loadTasks(); });
    tasksList.appendChild(li);
  }
}

for (const btn of taskFilterButtons) {
  btn.addEventListener('click', () => {
    for (const b of taskFilterButtons) b.classList.remove('active');
    btn.classList.add('active');
    taskFilter = btn.dataset.filter;
    loadTasks();
  });
}

taskForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  const title = document.getElementById('task-title').value.trim();
  if (!title) return;
  const due = document.getElementById('task-due').value;
  const desc = document.getElementById('task-desc').value;
  await fetchJSON('/api/tasks', { method: 'POST', body: JSON.stringify({ title, description: desc, due_at: due ? new Date(due).toISOString() : null }) });
  taskForm.reset();
  loadTasks();
});

// Events UI
const eventForm = document.getElementById('event-form');
const eventsList = document.getElementById('events');

async function loadEvents() {
  const events = await fetchJSON('/api/events');
  eventsList.innerHTML = '';
  for (const e of events) {
    const li = document.createElement('li');
    li.className = 'event';
    li.innerHTML = `
      <div style="width:10px;height:10px;border-radius:50%;background:#4e79a7"></div>
      <div>
        <div class="title">${e.title}</div>
        <div class="meta">${new Date(e.start_at).toLocaleString()} – ${new Date(e.end_at).toLocaleString()} ${e.location ? ' • ' + e.location : ''} ${e.description || ''}</div>
      </div>
      <div class="actions">
        <button class="delete">Delete</button>
      </div>
    `;
    li.querySelector('.delete').addEventListener('click', async () => { await fetchJSON(`/api/events/${e.id}`, { method: 'DELETE' }); loadEvents(); });
    eventsList.appendChild(li);
  }
}

eventForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  const title = document.getElementById('event-title').value.trim();
  if (!title) return;
  const start = document.getElementById('event-start').value;
  const end = document.getElementById('event-end').value;
  const location = document.getElementById('event-location').value;
  const desc = document.getElementById('event-desc').value;
  await fetchJSON('/api/events', { method: 'POST', body: JSON.stringify({ title, start_at: new Date(start).toISOString(), end_at: new Date(end).toISOString(), location, description: desc }) });
  eventForm.reset();
  loadEvents();
});

async function init() { await loadTasks(); await loadEvents(); }
window.addEventListener('DOMContentLoaded', init);
