package com.gaurav.jarvis.dto.image;

public class LoraSelectionDto {
    private String name;
    private Double strength;

    public LoraSelectionDto() {
    }

    public LoraSelectionDto(String name, Double strength) {
        this.name = name;
        this.strength = strength;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getStrength() {
        return strength;
    }

    public void setStrength(Double strength) {
        this.strength = strength;
    }
}
