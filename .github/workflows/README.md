### CI
```mermaid
flowchart TD
    A["Push or Pull Request to main"] --> B["Run CI Workflow"]
    B --> C["Workflow Lint"]
    B --> D["Backend Build and Tests"]
    B --> E["Frontend Build, Tests and Lint"]
    D --> F["Run Integration and E2E Tests"]
    E --> F
    C --> G["Build and Validate Docker Images"]
    D --> G
    E --> G
    F --> G
    G --> H["Download Backend and Frontend Artifacts"]
    H --> I["Build Docker Images"]
    I --> J["Run Trivy Security Scans"]
    J --> K["Start Docker Compose"]
    K --> L["Run Health Checks"]
    L --> M["Stop Docker Compose"]
    M --> N{"Push to main?"}
    N -->|Yes| O["Login to GitHub Container Registry"]
    O --> P["Tag Images with Commit SHA"]
    P --> Q["Push Images to GHCR"]
    N -->|No| R["Skip Image Publishing"]
```

### CD
```mermaid
flowchart TD
    A["Manual Workflow Dispatch"] --> B["Select Commit SHA"]
    B --> C{"Running on main?"}
    C -->|No| D["Deployment Skipped"]
    C -->|Yes| E["Validate Commit SHA"]
    E --> F["Deploy Backend to Render"]
    F --> G["Deploy Frontend to Render"]
    G --> H["Deployment Complete"]
```
