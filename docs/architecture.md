# Architecture

## Composants
```mermaid
flowchart LR
  Client --> GW[API Gateway]
  GW --> R[resource-service]
  GW --> A[allocation-service]
  GW --> N[notification-service]
  GW --> P[reporting-service]
  A -->|REST| R
  P -->|REST| R
  P -->|REST| A
  R -->|événements| K[(Kafka)]
  A -->|événements| K
  K --> N
  R --> F[(Firestore)]
  A --> F
  N --> F
```

## Classes du domaine
```mermaid
classDiagram
  class Resource { id; name; type; status; unitCost; capacityHoursPerDay }
  class Skill { name; level }
  class Availability { type; startDate; endDate }
  class Reservation
  class Allocation { id; taskId; projectId; startDate; endDate; percentage; status }
  Resource "1" --> "*" Skill
  Resource "1" --> "*" Availability
  Resource "1" --> "*" Reservation
  Resource "1" --> "*" Allocation
```

## Séquence : affecter une ressource
```mermaid
sequenceDiagram
  participant M as Manager
  participant A as allocation-service
  participant R as resource-service
  participant K as Kafka
  participant N as notification-service
  M->>A: POST /api/allocations
  A->>R: ressource et indisponibilités
  R-->>A: réponse
  A->>A: vérifie compétences et charge
  A->>K: ResourceAllocated
  K->>N: événement
  A-->>M: 201
```