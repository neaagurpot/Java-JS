from flask import Flask
from flask_sqlalchemy import SQLAlchemy
from flask_migrate import Migrate
import os

# Global extensions

db = SQLAlchemy()
migrate = Migrate()


def create_app():
    app = Flask(__name__)

    app.config['SQLALCHEMY_DATABASE_URI'] = os.getenv('DATABASE_URL', 'sqlite:///app.db')
    app.config['SQLALCHEMY_TRACK_MODIFICATIONS'] = False
    app.config['SECRET_KEY'] = os.getenv('SECRET_KEY', 'dev-secret-key')

    db.init_app(app)
    migrate.init_app(app, db)

    from .models import Task, Event  # noqa: F401
    from .routes import bp as main_bp
    app.register_blueprint(main_bp)

    @app.route('/health')
    def health():
        return {'status': 'ok'}

    # Ensure DB exists and seed example content on first run
    with app.app_context():
        db.create_all()
        # Seed only if both tables are empty to avoid partial duplicates
        if not Task.query.first() and not Event.query.first():
            from datetime import datetime, timedelta
            # Seed tasks
            seed_tasks = [
                Task(title="Set up project", description="Initialize repo and dependencies", completed=True),
                Task(title="Plan week", description="Outline key deliverables", due_at=datetime.utcnow() + timedelta(days=2)),
                Task(title="Team sync", description="Review progress and blockers", due_at=datetime.utcnow() + timedelta(days=1)),
            ]
            # Seed events
            start1 = datetime.utcnow() + timedelta(hours=2)
            end1 = start1 + timedelta(hours=1)
            start2 = datetime.utcnow() + timedelta(days=1, hours=3)
            end2 = start2 + timedelta(hours=2)
            seed_events = [
                Event(title="Kickoff", description="Project kickoff call", start_at=start1, end_at=end1, location="Zoom"),
                Event(title="1:1", description="Weekly 1:1", start_at=start2, end_at=end2, location="Office"),
            ]
            db.session.add_all(seed_tasks + seed_events)
            db.session.commit()

    return app
