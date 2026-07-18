# Grafana
Grafana doesn't talk to your application.
<br> It talks only to Prometheus.
```
Spring Boot
    │
    ▼
Prometheus
    │
    ▼
Grafana
```

## 1. Start Grafana
Using Docker:
```
docker run -d \
--name grafana \
-p 3000:3000 \
grafana/grafana
```
Open:
```
http://localhost:3000
```

### 2: Login
Default credentials:
```
Username: admin
Password: admin
```
Grafana will ask you to change the password on first login.

### 3: Add a Data Source
On the left sidebar:
```
Connections
    ↓
Data Sources
    ↓
Add Data Source
```
Choose:
```
Prometheus
```

###  4: Configure Prometheus URL

This is the only part where people usually get confused.

####  Case 1: Prometheus and Grafana both run in Docker (recommended)

If both containers are on the same Docker network, Grafana should use the Prometheus container name, for example:
```
http://prometheus:9090
```
The exact hostname depends on how you've started the containers or your Docker Compose configuration.

#### 2: Prometheus runs on your host machine

If Prometheus is running directly on your laptop:
```
http://host.docker.internal:9090
```
because Grafana is inside Docker and localhost refers to the Grafana container itself.

### 5: Create a Dashboard
```
Dashboards
    ↓
New Dashboard
    ↓
Add Visualization
```






