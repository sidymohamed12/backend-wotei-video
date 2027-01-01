# syntax=docker/dockerfile:1
FROM ghcr.io/astral-sh/uv:python3.12-bookworm-slim AS base
WORKDIR /app
ENV UV_LINK_MODE=copy UV_PYTHON_DOWNLOADS=never PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 \
    ANALYSE_MEDIA_MODELE=/modele/nudenet.onnx
COPY pyproject.toml uv.lock ./
RUN uv sync --frozen --no-dev --no-install-project

# Modèle NudeNet 320n, licence AGPL-3.0 (ADR 0012). L'empreinte refuse tout autre fichier. Jamais son dataset.
FROM base AS modele
ADD --checksum=sha256:5937dbd84e5d8e5de038f08ffea5a1bb50a08475776bf2b4795914ce0eaf0331 \
    https://files.pythonhosted.org/packages/1c/ee/1aa02d44ba958cc77e16ff1e41a0aac5e721037db7bf62b9c9d124917f87/nudenet-3.4.2-py3-none-any.whl \
    /source/nudenet.whl
RUN python -m zipfile -e /source/nudenet.whl /source && mkdir /modele \
    && cp /source/nudenet/320n.onnx /modele/nudenet.onnx \
    && cp /source/nudenet-3.4.2.dist-info/LICENSE /modele/LICENSE

# docker build --target test analyse-media
FROM base AS test
RUN uv sync --frozen --no-install-project
COPY --from=modele /modele /modele
COPY . .
RUN uv run --no-sync ruff check . && uv run --no-sync pytest

FROM python:3.15-slim-bookworm
WORKDIR /app
RUN useradd --system --no-create-home app
ENV PATH=/app/.venv/bin:$PATH PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 \
    ANALYSE_MEDIA_MODELE=/modele/nudenet.onnx
COPY --from=modele /modele /modele
COPY --from=base /app/.venv .venv
COPY analyse_media/ analyse_media/
USER app
EXPOSE 8000
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health/readiness')"]
CMD ["uvicorn", "analyse_media.application:demarrer", "--factory", "--host", "0.0.0.0", "--port", "8000", "--no-access-log"]
