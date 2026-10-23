package com.aerolux.model;

/**
 * Abstract Base Class: Passenger
 * Demonstrates Abstraction and Encapsulation.
 * Defines the contract for all passenger types and polymorphic discount calculations.
 */
public abstract class Passenger {
    private String name;
    private int age;

    public Passenger(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    /**
     * Abstract method: Subclasses must provide their specific discount percentage.
     * Regular: 0.0%
     * Student: 10.0%
     */
    public abstract double getDiscountPercentage();

    public String getPassengerType() {
        return "Passenger";
    }
}
