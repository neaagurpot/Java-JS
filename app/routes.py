from flask import Blueprint, render_template, request, jsonify, current_app
from datetime import datetime
from . import db
from .models import Task, Event

bp = Blueprint('main', __name__)


@bp.route('/')
def index():
    return render_template('index.html')


# --- Tasks API ---
@bp.route('/api/tasks', methods=['GET'])
def list_tasks():
    q = Task.query
    status = request.args.get('status')
    if status == 'completed':
        q = q.filter_by(completed=True)
    elif status == 'active':
        q = q.filter_by(completed=False)

    tasks = q.order_by(Task.due_at.is_(None), Task.due_at.asc()).all()
    return jsonify([t.to_dict() for t in tasks])


@bp.route('/api/tasks', methods=['POST'])
def create_task():
    data = request.get_json() or {}
    title = data.get('title')
    if not title:
        return {'error': 'title is required'}, 400
    due_at = None
    if data.get('due_at'):
        try:
            due_at = datetime.fromisoformat(data['due_at'])
        except Exception:
            return {'error': 'invalid due_at isoformat'}, 400
    task = Task(title=title, description=data.get('description'), due_at=due_at)
    db.session.add(task)
    db.session.commit()
    return task.to_dict(), 201


@bp.route('/api/tasks/<int:task_id>', methods=['PATCH'])
def update_task(task_id):
    task = Task.query.get_or_404(task_id)
    data = request.get_json() or {}
    if 'title' in data and data['title']:
        task.title = data['title']
    if 'description' in data:
        task.description = data['description']
    if 'due_at' in data:
        task.due_at = datetime.fromisoformat(data['due_at']) if data['due_at'] else None
    if 'completed' in data:
        task.completed = bool(data['completed'])
    db.session.commit()
    return task.to_dict()


@bp.route('/api/tasks/<int:task_id>', methods=['DELETE'])
def delete_task(task_id):
    task = Task.query.get_or_404(task_id)
    db.session.delete(task)
    db.session.commit()
    return {'status': 'deleted'}


# --- Events API ---
@bp.route('/api/events', methods=['GET'])
def list_events():
    start = request.args.get('start')
    end = request.args.get('end')
    q = Event.query
    if start:
        q = q.filter(Event.end_at >= datetime.fromisoformat(start))
    if end:
        q = q.filter(Event.start_at <= datetime.fromisoformat(end))
    events = q.order_by(Event.start_at.asc()).all()
    return jsonify([e.to_dict() for e in events])


@bp.route('/api/events', methods=['POST'])
def create_event():
    data = request.get_json() or {}
    required = ['title', 'start_at', 'end_at']
    if not all(k in data and data[k] for k in required):
        return {'error': 'title, start_at, end_at are required'}, 400
    try:
        start_at = datetime.fromisoformat(data['start_at'])
        end_at = datetime.fromisoformat(data['end_at'])
    except Exception:
        return {'error': 'invalid datetime isoformat'}, 400
    event = Event(title=data['title'], description=data.get('description'), start_at=start_at, end_at=end_at, location=data.get('location'))
    db.session.add(event)
    db.session.commit()
    return event.to_dict(), 201


@bp.route('/api/events/<int:event_id>', methods=['PATCH'])
def update_event(event_id):
    event = Event.query.get_or_404(event_id)
    data = request.get_json() or {}
    if 'title' in data and data['title']:
        event.title = data['title']
    if 'description' in data:
        event.description = data['description']
    if 'start_at' in data:
        event.start_at = datetime.fromisoformat(data['start_at']) if data['start_at'] else event.start_at
    if 'end_at' in data:
        event.end_at = datetime.fromisoformat(data['end_at']) if data['end_at'] else event.end_at
    if 'location' in data:
        event.location = data['location']
    db.session.commit()
    return event.to_dict()


@bp.route('/api/events/<int:event_id>', methods=['DELETE'])
def delete_event(event_id):
    event = Event.query.get_or_404(event_id)
    db.session.delete(event)
    db.session.commit()
    return {'status': 'deleted'}
