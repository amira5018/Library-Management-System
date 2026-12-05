package com.library.shared.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Times each service-layer method. Writes to logs/timing.log. Never logs arguments or results. */
@Aspect
@Component
public class TimingAspect {

    private static final Logger TIMING = LoggerFactory.getLogger("TIMING");
    static final long SLOW_MS = 500;

    @Around("within(com.library..service..*)")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            return pjp.proceed();
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            String name = pjp.getSignature().getDeclaringType().getSimpleName() + "." + pjp.getSignature().getName();
            if (ms > SLOW_MS) {
                TIMING.warn("SLOW {} {}ms", name, ms);
            } else {
                TIMING.info("{} {}ms", name, ms);
            }
        }
    }
}
