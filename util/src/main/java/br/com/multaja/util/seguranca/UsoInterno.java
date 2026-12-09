package br.com.multaja.util.seguranca;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// marca endpoints que so podem ser chamados por outro microsservico (exigem o token interno)
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UsoInterno {
}
