
CREATE TABLE documents (

    id BIGSERIAL PRIMARY KEY,

    tenant_id BIGINT NOT NULL,

    uploaded_by BIGINT NOT NULL,

    file_name VARCHAR(255) NOT NULL,

    file_type VARCHAR(20) NOT NULL,

    file_size BIGINT NOT NULL,

    storage_path VARCHAR(1000) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'UPLOADED',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_documents_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants(id),

    CONSTRAINT fk_documents_uploaded_by
        FOREIGN KEY (uploaded_by)
        REFERENCES users(id),

    CONSTRAINT chk_documents_file_type
        CHECK (file_type IN ('PDF', 'DOCX', 'TXT')),

    CONSTRAINT chk_documents_file_size
        CHECK (file_size > 0),

    CONSTRAINT chk_documents_status
        CHECK (status IN ('UPLOADED', 'PROCESSING', 'COMPLETED', 'FAILED'))
);

CREATE INDEX idx_documents_tenant_id
    ON documents(tenant_id);

CREATE INDEX idx_documents_uploaded_by
    ON documents(uploaded_by);

CREATE INDEX idx_documents_status
    ON documents(status);
