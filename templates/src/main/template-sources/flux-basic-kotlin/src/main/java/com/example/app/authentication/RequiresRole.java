package com.example.app.authentication;

import io.fluxzero.sdk.tracking.handling.authentication.RequiresAnyRole;

import java.lang.annotation.Documented;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PACKAGE;
import static java.lang.annotation.ElementType.TYPE;

/**
 * Requires one of the given roles. Written in Java so that a role is mandatory: a Kotlin annotation with a
 * {@code vararg} could be used without any role, which requires nothing.
 */
@Target({TYPE, METHOD, PACKAGE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@RequiresAnyRole
public @interface RequiresRole {
    Role[] value();
}
