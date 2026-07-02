package com.dsems.annotation;

import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audit {
    AuditAction action();
    AuditModule module();
    String description() default "";
}
