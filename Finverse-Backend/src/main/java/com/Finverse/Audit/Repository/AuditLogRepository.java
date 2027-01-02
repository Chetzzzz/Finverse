package com.Finverse.Audit.Repository;

import com.Finverse.Audit.Entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog,Long> {




}
