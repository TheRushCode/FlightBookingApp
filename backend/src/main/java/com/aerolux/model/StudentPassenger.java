package com.aerolux.model;

/**
 * StudentPassenger subclass.
 * Demonstrates Inheritance and Polymorphism.
 * Student passenger entitled to a 10% educational discount.
 */
public class StudentPassenger extends Passenger {

    public StudentPassenger(String name, int age) {
        super(name, age);
    }

    @Override
    public double getDiscountPercentage() {
        return 10.0;
    }

    @Override
    public String getPassengerType() {
        return "Student";
    }
}
