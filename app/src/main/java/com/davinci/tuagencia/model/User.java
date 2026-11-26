package com.davinci.tuagencia.model;

import java.io.Serializable;

/**
 * Modelo de datos para Usuarios del sistema (Clase 06: Serializable para Bundle).
 * Incluye diferenciación de roles: ADMIN, PARTICULAR y AGENCIA.
 */
public class User implements Serializable {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_PARTICULAR = "PARTICULAR";
    public static final String ROLE_AGENCIA = "AGENCIA";

    private int id;
    private String nombre;
    private String email;
    private String password;
    private String telefono;
    private String rol;
    private String fechaRegistro;

    public User() {
        this.rol = ROLE_PARTICULAR;
    }

    public User(int id, String nombre, String email, String password, String telefono, String rol, String fechaRegistro) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.password = password;
        this.telefono = telefono;
        this.rol = (rol != null && !rol.isEmpty()) ? rol : ROLE_PARTICULAR;
        this.fechaRegistro = fechaRegistro;
    }

    public User(String nombre, String email, String password, String telefono, String rol, String fechaRegistro) {
        this.nombre = nombre;
        this.email = email;
        this.password = password;
        this.telefono = telefono;
        this.rol = (rol != null && !rol.isEmpty()) ? rol : ROLE_PARTICULAR;
        this.fechaRegistro = fechaRegistro;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(String fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
