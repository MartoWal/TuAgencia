package com.davinci.tuagencia.model;

import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Entidad que representa un Vehículo dentro del catálogo y stock comercial de una concesionaria.
 */
public class Vehicle implements Serializable {

    public static final String CONDITION_0KM = "0KM";
    public static final String CONDITION_USADO = "USADO";

    public static final String CURRENCY_ARS = "ARS";
    public static final String CURRENCY_USD = "USD";

    public static final String TRANSMISSION_AUTOMATICA = "AUTOMATICA";
    public static final String TRANSMISSION_MANUAL = "MANUAL";

    public static final String FUEL_NAFTA = "NAFTA";
    public static final String FUEL_DIESEL = "DIESEL";
    public static final String FUEL_HIBRIDO = "HIBRIDO";
    public static final String FUEL_ELECTRICO = "ELECTRICO";

    public static final String STATUS_DISPONIBLE = "DISPONIBLE";
    public static final String STATUS_RESERVADO = "RESERVADO";
    public static final String STATUS_VENDIDO = "VENDIDO";
    public static final String STATUS_PAUSADO = "PAUSADO";

    private int id;
    private int agencyId;
    private String brand;
    private String model;
    private String version;
    private int year;
    private double price;
    private String currency;
    private int mileage;
    private String condition;
    private String transmission;
    private String fuelType;
    private String color;
    private String imagePath;
    private String description;
    private String status;
    private String createdAt;
    private String updatedAt;

    public Vehicle() {
        this.currency = CURRENCY_ARS;
        this.condition = CONDITION_USADO;
        this.transmission = TRANSMISSION_AUTOMATICA;
        this.fuelType = FUEL_NAFTA;
        this.status = STATUS_DISPONIBLE;
    }

    public Vehicle(int agencyId, String brand, String model, String version, int year,
                   double price, String currency, int mileage, String condition,
                   String transmission, String fuelType, String color, String imagePath,
                   String description, String status) {
        this.agencyId = agencyId;
        this.brand = brand;
        this.model = model;
        this.version = version;
        this.year = year;
        this.price = price;
        this.currency = currency;
        this.mileage = mileage;
        this.condition = condition;
        this.transmission = transmission;
        this.fuelType = fuelType;
        this.color = color;
        this.imagePath = imagePath;
        this.description = description;
        this.status = status;
    }

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getAgencyId() { return agencyId; }
    public void setAgencyId(int agencyId) { this.agencyId = agencyId; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public int getMileage() { return mileage; }
    public void setMileage(int mileage) { this.mileage = mileage; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }

    public String getTransmission() { return transmission; }
    public void setTransmission(String transmission) { this.transmission = transmission; }

    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    // Métodos utilitarios de presentación
    public String getFullTitle() {
        if (version != null && !version.trim().isEmpty()) {
            return brand + " " + model + " " + version;
        }
        return brand + " " + model;
    }

    public String getFormattedPrice() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("es", "AR"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        String formattedNumber = formatter.format(price);

        if (CURRENCY_USD.equalsIgnoreCase(currency)) {
            return "USD " + formattedNumber;
        } else {
            return "$ " + formattedNumber;
        }
    }

    public String getFormattedMileage() {
        if (CONDITION_0KM.equalsIgnoreCase(condition) || mileage <= 0) {
            return "0 km";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("es", "AR"));
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(mileage) + " km";
    }

    public boolean isZeroKm() {
        return CONDITION_0KM.equalsIgnoreCase(condition);
    }

    public boolean isAvailable() {
        return STATUS_DISPONIBLE.equalsIgnoreCase(status);
    }
}
