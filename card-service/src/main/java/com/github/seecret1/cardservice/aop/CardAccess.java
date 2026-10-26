package com.github.seecret1.cardservice.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CardAccess {

    CardResource resource();

    AccessMode mode();

    int idArgument() default 0;
}
