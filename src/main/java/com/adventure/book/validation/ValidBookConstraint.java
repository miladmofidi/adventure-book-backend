package com.adventure.book.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBookConstraint {
    String message() default "Book validation failed";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
