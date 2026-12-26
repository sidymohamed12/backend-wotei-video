# syntax=docker/dockerfile:1
FROM ghcr.io/astral-sh/uv:python3.12-bookworm-slim AS base
WORKDIR /app
ENV UV_LINK_MODE=copy UV_PYTHON_DOWNLOADS=never PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 \
    ANALYSE_MEDIA_MODELE=/modele/nudite.onnx
COPY pyproject.toml uv.lock ./
RUN uv sync --frozen --no-dev --no-install-project

# Modèle Marqo, licence Apache-2.0. L'empreinte refuse tout autre fichier.
FROM base AS modele
ADD --checksum=sha256:6bf2e0f64a1d20169736c2836e3a787b12379fdc08ba87f7d94a7a3d58eeefce \
    https://huggingface.co/Marqo/nsfw-image-detection-384/resolve/0c26ec22111b83f106d72a55f611ec35962bcb65/model.safetensors \
    /source/model.safetensors
RUN uv sync --frozen --no-install-project --only-group conversion
COPY convertir.py ./
RUN mkdir /modele && uv run --no-sync convertir.py /source/model.safetensors /modele/nudite.onnx

# docker build --target test analyse-media
FROM base AS test
RUN uv sync --frozen --no-install-project
COPY --from=modele /modele /modele
COPY . .
RUN uv run --no-sync ruff check . && uv run --no-sync pytest

FROM python:3.12-slim-bookworm
WORKDIR /app
RUN useradd --system --no-create-home app
ENV PATH=/app/.venv/bin:$PATH PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 \
    ANALYSE_MEDIA_MODELE=/modele/nudite.onnx
COPY --from=modele /modele /modele
COPY --from=base /app/.venv .venv
COPY analyse_media/ analyse_media/
USER app
EXPOSE 8000
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health/readiness')"]
CMD ["uvicorn", "analyse_media.application:demarrer", "--factory", "--host", "0.0.0.0", "--port", "8000", "--no-access-log"]
