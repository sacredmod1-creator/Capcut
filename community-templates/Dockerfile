FROM python:3.13-slim
WORKDIR /app
COPY server.py /app/server.py
RUN mkdir /data && chown 65534:65534 /data
USER 65534:65534
EXPOSE 8787
VOLUME /data
CMD ["python","/app/server.py","--bind","0.0.0.0","--port","8787","--db","/data/templates.sqlite3"]
