package com.library.shared.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Records each successful write call (POST/PUT/PATCH/DELETE) on a controller. Writes to logs/audit.log. */
@Aspect
@Component
public class AuditAspect {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    @AfterReturning("within(com.library..controller..*) && ("
            + "@annotation(org.springframework.web.bind.annotation.PostMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PutMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PatchMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.DeleteMapping))")
    public void audit(JoinPoint jp) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = (auth == null || !auth.isAuthenticated()) ? "anonymous" : auth.getName();
        AUDIT.info("actor={} action={}.{}", actor,
                jp.getSignature().getDeclaringType().getSimpleName(), jp.getSignature().getName());
    }
}
