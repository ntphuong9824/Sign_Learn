FROM python:3.11-slim

ENV PYTHONUNBUFFERED=True

# Cài system dependencies
RUN apt-get update && apt-get install -y \
    git curl libgl1-mesa-glx libglib2.0-0 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Cài Python packages
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Download lexicon ASL (baked vào image để tránh download mỗi lần start)
RUN python -c "
import sys
from spoken_to_signed.bin.download_lexicon import main
sys.argv = ['download_lexicon', '--name', 'signsuisse', '--directory', '/app/lexicons']
main()
"

COPY app.py .

# HuggingFace Spaces yêu cầu port 7860
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "7860"]