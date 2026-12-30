package com.Finverse.Audit.Service;


import com.Finverse.Audit.Entity.AuditLog;
import com.Finverse.Audit.Repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditLogService {


    private final AuditLogRepository auditLogRepository;


    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }



        public void logAction (Long userId, String action,
                               String description, String referenceNumber){


            AuditLog auditLog = new AuditLog(

                    userId,
                    action,
                    description,
                    referenceNumber,
                    LocalDateTime.now()

            );


            auditLogRepository.save(auditLog);

        }

}
