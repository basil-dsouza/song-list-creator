# Infrastructure & Configuration

## Google App Engine (Standard Environment)
The application runs on the Java 21 Runtime (`instance_class: F1`, `min_idle_instances: 0`, `max_instances: 1`).

### Modules
- **songlistcreator-appengine**: The web service entry point.

### Datastore
We use Google Cloud Datastore (NoSQL) for persistence.

#### Configuration
- `application.properties`: Contains Spring Cloud GCP settings.
  ```properties
  spring.cloud.gcp.datastore.enabled=true
  spring.cloud.gcp.datastore.namespace=songlistcreator
  ```

#### Repositories
We use Spring Data Datastore with `*Record` entities and `*RecordRepository` interfaces:
- `SongRecordRepository` / `SongRecord` (`songs` Kind)
- `SetListRecord` (`setlists` Kind)
- `AllowedUserRecord` (`allowed_users` Kind)
- `KeyboardRecord`, `KeyboardStyleRecord`, `VoiceRecord`, `SongArrangerConfigRecord`

### Dependencies
- `spring-cloud-gcp-starter-data-datastore`: For Datastore access.
- `spring-boot-starter-web`: For REST API.

## Artifact & Storage Cleanup Policies

### Artifact Registry (`gae-standard` in `us-central1`)
Retention rules are defined in `songlistcreator-appengine/infra/artifact-registry-cleanup-policy.json`:
- **Keep** the 3 most recent image versions (`mostRecentVersions.keepCount: 3`).
- **Delete** any older versions older than 10 days (`olderThan: "864000s"`, `tagState: "ANY"` so older App Engine `operation-...` tagged images are also cleaned up).

To apply or update the policy:
```bash
gcloud artifacts repositories set-cleanup-policies gae-standard \
  --location=us-central1 \
  --project=set-list-creator \
  --policy=songlistcreator-appengine/infra/artifact-registry-cleanup-policy.json \
  --no-dry-run
```

### Legacy GCS Artifacts Bucket (`gs://us.artifacts.set-list-creator.appspot.com`)
Lifecycle rules are defined in `songlistcreator-appengine/infra/legacy-artifacts-lifecycle.json`:
- **Delete** objects older than 10 days (`condition.age: 10`).

To apply or update the lifecycle policy:
```bash
gcloud storage buckets update gs://us.artifacts.set-list-creator.appspot.com \
  --lifecycle-file=songlistcreator-appengine/infra/legacy-artifacts-lifecycle.json
```
