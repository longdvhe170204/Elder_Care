CREATE TABLE management_delegation (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assignment_id BIGINT NOT NULL,
    capability ENUM('CARE_CREATE','CARE_UPDATE','ACTIVITY_MANAGE') NOT NULL,
    actor_id BIGINT NOT NULL,
    effective_from DATETIME(6) NOT NULL,
    effective_to DATETIME(6) NULL,
    FOREIGN KEY (assignment_id) REFERENCES permission_assignment(id),
    FOREIGN KEY (actor_id) REFERENCES account(id),
    KEY idx_delegation_period (assignment_id, effective_to)
) ENGINE = InnoDB COMMENT = 'DataGroup=CATALOG';
