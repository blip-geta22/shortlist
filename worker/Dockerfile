FROM python:3.12-slim
WORKDIR /app
COPY pyproject.toml ./
COPY shortlist_worker ./shortlist_worker
RUN pip install --no-cache-dir .
# No public HTTP endpoint: the worker only polls the Postgres queue.
# DATABASE_URL is supplied by Docker Compose.
CMD ["python", "-m", "shortlist_worker"]
