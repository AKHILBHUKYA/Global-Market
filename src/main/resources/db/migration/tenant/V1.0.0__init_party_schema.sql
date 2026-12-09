-- Party Schema Initialization
CREATE TABLE party (
    party_id UUID PRIMARY KEY,
    party_type VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE person (
    party_id UUID PRIMARY KEY REFERENCES party(party_id),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    email VARCHAR(255)
);

CREATE TABLE party_group (
    party_id UUID PRIMARY KEY REFERENCES party(party_id),
    group_name VARCHAR(255)
);

CREATE TABLE contact_mech (
    contact_mech_id UUID PRIMARY KEY,
    party_id UUID REFERENCES party(party_id),
    contact_mech_type VARCHAR(50),
    info_string VARCHAR(255)
);
