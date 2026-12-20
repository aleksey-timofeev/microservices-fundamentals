# Grafana provisioning

Commit this directory to the repository so reviewers get the Prometheus datasource
and Microservices dashboard automatically when they start the Compose stack.

Mount these paths in the Grafana service:

```yaml
volumes:
  - grafana-data:/var/lib/grafana
  - ./observability/grafana/provisioning:/etc/grafana/provisioning:ro
  - ./observability/grafana/dashboards:/var/lib/grafana/dashboards:ro
```

Place `microservices-grafana-dashboard.json` in:
`observability/grafana/dashboards/microservices-grafana-dashboard.json`

The datasource URL assumes the Compose service is named `prometheus` and listens
on container port 9090. If the actual Compose service name differs, update
`provisioning/datasources/prometheus.yml`.

The dashboard is provisioned automatically; no manual import is required.
