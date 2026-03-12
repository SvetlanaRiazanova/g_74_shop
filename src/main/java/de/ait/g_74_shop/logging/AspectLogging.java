package de.ait.g_74_shop.logging;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class AspectLogging {

    private final Logger logger = LoggerFactory.getLogger(AspectLogging.class);

    @Pointcut("execution(* de.ait.g_74_shop.service..*(..))")
    public void anyMethodInAnyService() {}

    @Before("anyMethodInAnyService()")
    public void beforeAnyMethodInAnyService(JoinPoint joinPoint) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        logger.debug("Method {} of the class {} called with arguments: {}",
                methodName, className, Arrays.toString(args));
    }

    @After("anyMethodInAnyService()")
    public void afterAnyMethodInAnyService(JoinPoint joinPoint) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        logger.debug("Method {} of the class {} finished its work", methodName, className);
    }

    @AfterReturning(
            pointcut = "anyMethodInAnyService()",
            returning = "result"
    )
    public void afterReturningAnyMethodInAnyService(JoinPoint joinPoint, Object result) {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        logger.debug("Method {} of the class {} successfully returned result: {}",
                methodName, className, result);
    }

    @AfterThrowing(
            pointcut = "anyMethodInAnyService()",
            throwing = "e"
    )
    public void afterThrowingAnyMethodInAnyService(JoinPoint joinPoint, Exception e) {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        logger.warn("Method {} of the class {} threw an exception",
                methodName, className, e);
    }
}
