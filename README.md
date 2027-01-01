## Phase 2 – Document Upload & Ingestion Pipeline

Implemented a document ingestion pipeline that allows authenticated users to upload PDF, DOCX, and TXT files. The system extracts text from uploaded documents, splits it into smaller chunks, stores original files in SeaweedFS, and persists document metadata and extracted chunks in PostgreSQL.

**Key Features:**
- Multi-format document upload (PDF, DOCX, TXT).
- Text extraction using Apache PDFBox and Apache POI.
- Text chunking with configurable size and overlap.
- S3-compatible file storage using SeaweedFS.
- Document metadata and chunk persistence using PostgreSQL.
- Tenant-scoped document retrieval and deletion.
- REST APIs for document management.

**Tech Stack:** Java 17, Spring Boot, Spring Data JPA, PostgreSQL, SeaweedFS, MinIO SDK, Apache PDFBox, Apache POI, Flyway.
