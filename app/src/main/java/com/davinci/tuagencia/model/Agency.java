package com.davinci.tuagencia.model;

import java.io.Serializable;

/**
 * Modelo de datos para Concesionarias de Autos (Clase 06 y Consigna del TP).
 */
public class Agency implements Serializable {

    private int id;
    private int userId;
    private String nombre;
    private String razonSocial;
    private String cuit;
    private String direccion;
    private String ciudad;
    private String provincia;
    private String telefono;
    private String email;
    private String web;
    private double latitud;
    private double longitud;
    private String marcas;
    private String tipoVehiculos; // "0km", "Usados", "Ambos"
    private float calificacion;   // 0.0 (sin calificaciones) o 1.0 a 5.0
    private int cantidadCalificaciones;
    private int cantidadVehiculos;
    private String coverImageUrl;
    private String fechaCreacion;

    public Agency() {
    }

    public Agency(int id, String nombre, String razonSocial, String cuit, String direccion,
                  String ciudad, String provincia, String telefono, String email, String web,
                  double latitud, double longitud, String marcas, String tipoVehiculos,
                  float calificacion, String fechaCreacion) {
        this.id = id;
        this.nombre = nombre;
        this.razonSocial = razonSocial;
        this.cuit = cuit;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.telefono = telefono;
        this.email = email;
        this.web = web;
        this.latitud = latitud;
        this.longitud = longitud;
        this.marcas = marcas;
        this.tipoVehiculos = tipoVehiculos;
        this.calificacion = calificacion;
        this.fechaCreacion = fechaCreacion;
    }

    public Agency(String nombre, String razonSocial, String cuit, String direccion,
                  String ciudad, String provincia, String telefono, String email, String web,
                  double latitud, double longitud, String marcas, String tipoVehiculos,
                  float calificacion, String fechaCreacion) {
        this(nombre, razonSocial, cuit, direccion, ciudad, provincia, telefono, email, web,
                latitud, longitud, marcas, tipoVehiculos, calificacion, fechaCreacion, 0);
    }

    public Agency(int id, String nombre, String razonSocial, String cuit, String direccion,
                  String ciudad, String provincia, String telefono, String email, String web,
                  double latitud, double longitud, String marcas, String tipoVehiculos,
                  float calificacion, String fechaCreacion, int userId) {
        this(id, nombre, razonSocial, cuit, direccion, ciudad, provincia, telefono, email, web,
                latitud, longitud, marcas, tipoVehiculos, calificacion, fechaCreacion);
        this.userId = userId;
    }

    public Agency(String nombre, String razonSocial, String cuit, String direccion,
                  String ciudad, String provincia, String telefono, String email, String web,
                  double latitud, double longitud, String marcas, String tipoVehiculos,
                  float calificacion, String fechaCreacion, int userId) {
        this.userId = userId;
        this.nombre = nombre;
        this.razonSocial = razonSocial;
        this.cuit = cuit;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.telefono = telefono;
        this.email = email;
        this.web = web;
        this.latitud = latitud;
        this.longitud = longitud;
        this.marcas = marcas;
        this.tipoVehiculos = tipoVehiculos;
        this.calificacion = calificacion;
        this.fechaCreacion = fechaCreacion;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getCuit() {
        return cuit;
    }

    public void setCuit(String cuit) {
        this.cuit = cuit;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getWeb() {
        return web;
    }

    public void setWeb(String web) {
        this.web = web;
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }

    public String getMarcas() {
        return marcas;
    }

    public void setMarcas(String marcas) {
        this.marcas = marcas;
    }

    public String getTipoVehiculos() {
        return tipoVehiculos;
    }

    public void setTipoVehiculos(String tipoVehiculos) {
        this.tipoVehiculos = tipoVehiculos;
    }

    public float getCalificacion() {
        return calificacion;
    }

    public void setCalificacion(float calificacion) {
        this.calificacion = calificacion;
    }

    public int getCantidadCalificaciones() {
        return cantidadCalificaciones;
    }

    public void setCantidadCalificaciones(int cantidadCalificaciones) {
        this.cantidadCalificaciones = cantidadCalificaciones;
    }

    public int getCantidadVehiculos() {
        return cantidadVehiculos;
    }

    public void setCantidadVehiculos(int cantidadVehiculos) {
        this.cantidadVehiculos = cantidadVehiculos;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
    }

    public String getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(String fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
