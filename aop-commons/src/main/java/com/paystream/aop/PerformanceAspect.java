package com.paystream.aop;

import com.paystream.aop.annotation.Monitored;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@AllArgsConstructor
public class PerformanceAspect {


    private final MeterRegistry meterRegistry;

    @Around("@annotation(monitored)")
    public Object measureExecutionTime(ProceedingJoinPoint pjp, Monitored monitored) throws Throwable{

        String className = pjp.getTarget().getClass().getName();
        String methodName = pjp.getSignature().getName();


        log.debug("Entering {} , {}",className,methodName);

        Timer.Sample sample = Timer.start(meterRegistry);

        try{
            Object result = pjp.proceed();
            log.debug("Exiting {} {}",className,methodName);
            return result;
        }
        catch (Throwable ex){
            log.error("Error occured in {} {}", className, methodName);
            throw ex;
        }
        finally {
            sample.stop(Timer.builder("method.execution.time")
                    .tag("class",className)
                    .tag("method", methodName)
                    .tag("label", monitored.value().isEmpty()? methodName : monitored.value())
                    .register(meterRegistry)
            );
        }
    }


}
