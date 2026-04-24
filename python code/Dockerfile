FROM python:3.11-slim

WORKDIR /app

RUN pip install --no-cache-dir flask flask-cors

COPY . .

EXPOSE 5000

ENTRYPOINT ["python", "app.py"]
